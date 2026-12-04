package org.kenjinx.android.views

import android.app.Activity
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.preference.PreferenceManager
import org.kenjinx.android.R
import org.kenjinx.android.RegionCode
import org.kenjinx.android.SystemLanguage
import org.kenjinx.android.ui.theme.LocalGlassColors
import org.kenjinx.android.ui.theme.glassBackdropBrush
import org.kenjinx.android.viewmodels.MemoryConfiguration
import org.kenjinx.android.viewmodels.MemoryManagerMode
import org.kenjinx.android.viewmodels.PerGameSettings
import org.kenjinx.android.viewmodels.PerGameSettingsStore
import org.kenjinx.android.viewmodels.QuickSettings
import org.kenjinx.android.viewmodels.VSyncMode
import org.kenjinx.android.widgets.SimpleAlertDialog

// Per-game settings screen, laid out like the general settings screen:
// the important tabs across the top (System, Graphics, CPU), the same
// sections and rows inside each tab. Every setting is either an explicit
// per-game value or null (follows the global setting). A row shows the
// effective value; a bullet before its title marks a setting changed
// for this game.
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
    var aspectRatio by remember { mutableStateOf(initial.aspectRatio) }
    var enableShaderCache by remember { mutableStateOf(initial.enableShaderCache) }
    var enableTextureRecompression by remember { mutableStateOf(initial.enableTextureRecompression) }
    var enableMacroHLE by remember { mutableStateOf(initial.enableMacroHLE) }
    // CPU tab
    var useNce by remember { mutableStateOf(initial.useNce) }
    var enablePptc by remember { mutableStateOf(initial.enablePptc) }
    var enableLowPowerPptc by remember { mutableStateOf(initial.enableLowPowerPptc) }
    var enableJitCacheEviction by remember { mutableStateOf(initial.enableJitCacheEviction) }
    var memoryManagerMode by remember { mutableStateOf(initial.memoryManagerMode) }

    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    val showResetDialog = remember { mutableStateOf(false) }

    // The important tabs of the general settings screen, in the same
    // order. Input, Interface and Logging stay global.
    val categories = listOf(
        Triple(stringResource(R.string.settings_tab_system), Icons.Outlined.Settings, 0),
        Triple(stringResource(R.string.section_graphics), Icons.Outlined.ColorLens, 1),
        Triple(stringResource(R.string.settings_tab_cpu), Icons.Outlined.Speed, 2),
    )

    val glass = LocalGlassColors.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    SimpleAlertDialog.Confirmation(
        showDialog = showResetDialog,
        title = stringResource(R.string.per_game_reset),
        message = stringResource(R.string.per_game_reset_message),
        confirmText = stringResource(R.string.action_reset),
        dismissText = stringResource(R.string.common_cancel),
        onConfirm = {
            systemLanguage = null
            regionCode = null
            vSyncMode = null
            memoryConfiguration = null
            enableFsIntegrityChecks = null
            ignoreMissingServices = null
            enablePerformanceMode = null
            resScale = null
            maxAnisotropy = null
            disableThreadedRendering = null
            aspectRatio = null
            enableShaderCache = null
            enableTextureRecompression = null
            enableMacroHLE = null
            useNce = null
            enablePptc = null
            enableLowPowerPptc = null
            enableJitCacheEviction = null
            memoryManagerMode = null
        }
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(glassBackdropBrush(MaterialTheme.colorScheme, isDark))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Reset clears every override in this dialog; Save applies it.
                    TextButton(onClick = { showResetDialog.value = true }) { Text(stringResource(R.string.per_game_reset)) }

                    Row {
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
                        TextButton(onClick = {
                            val ok = PerGameSettingsStore.save(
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
                                    vSyncMode = vSyncMode,
                                    enableMacroHLE = enableMacroHLE,
                                    enableShaderCache = enableShaderCache,
                                    enableTextureRecompression = enableTextureRecompression,
                                    disableThreadedRendering = disableThreadedRendering,
                                    aspectRatio = aspectRatio,
                                    enableFsIntegrityChecks = enableFsIntegrityChecks,
                                    ignoreMissingServices = ignoreMissingServices,
                                    enablePerformanceMode = enablePerformanceMode,
                                    systemLanguage = systemLanguage,
                                    regionCode = regionCode,
                                )
                            )
                            if (ok) {
                                onDismiss()
                            } else {
                                Toast.makeText(
                                    activity,
                                    activity.getString(R.string.per_game_save_failed),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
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
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.fillTop,
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedCategoryIndex == index,
                                selectedBorderColor = MaterialTheme.colorScheme.primary,
                                selectedBorderWidth = 1.5.dp
                            )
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
                            global, globalLanguage, globalRegion,
                            systemLanguage, { systemLanguage = it },
                            regionCode, { regionCode = it },
                            vSyncMode, { vSyncMode = it },
                            memoryConfiguration, { memoryConfiguration = it },
                            enableFsIntegrityChecks, { enableFsIntegrityChecks = it },
                            ignoreMissingServices, { ignoreMissingServices = it },
                            enablePerformanceMode, { enablePerformanceMode = it }
                        )
                        1 -> GraphicsTab(
                            global,
                            resScale, { resScale = it },
                            maxAnisotropy, { maxAnisotropy = it },
                            disableThreadedRendering, { disableThreadedRendering = it },
                            aspectRatio, { aspectRatio = it },
                            enableShaderCache, { enableShaderCache = it },
                            enableTextureRecompression, { enableTextureRecompression = it },
                            enableMacroHLE, { enableMacroHLE = it }
                        )
                        2 -> CpuTab(
                            global,
                            useNce, { useNce = it },
                            enablePptc, { enablePptc = it },
                            enableLowPowerPptc, { enableLowPowerPptc = it },
                            enableJitCacheEviction, { enableJitCacheEviction = it },
                            memoryManagerMode, { memoryManagerMode = it }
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

// Per-game row: a reset button on a changed row clears that one override.
@Composable
private fun PerGameRow(
    overrideSet: Boolean,
    onReset: () -> Unit,
    content: @Composable () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.weight(1f)) { content() }
        if (overrideSet) {
            IconButton(onClick = onReset) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.per_game_reset),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// --- System tab ---
@Composable
private fun SystemTab(
    global: QuickSettings,
    globalLanguage: SystemLanguage,
    globalRegion: RegionCode,
    systemLanguage: SystemLanguage?, onSystemLanguage: (SystemLanguage?) -> Unit,
    regionCode: RegionCode?, onRegionCode: (RegionCode?) -> Unit,
    vSyncMode: VSyncMode?, onVSyncMode: (VSyncMode?) -> Unit,
    memoryConfiguration: MemoryConfiguration?, onMemoryConfiguration: (MemoryConfiguration?) -> Unit,
    enableFsIntegrityChecks: Boolean?, onEnableFsIntegrityChecks: (Boolean?) -> Unit,
    ignoreMissingServices: Boolean?, onIgnoreMissingServices: (Boolean?) -> Unit,
    enablePerformanceMode: Boolean?, onEnablePerformanceMode: (Boolean?) -> Unit
) {
    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_region_language)) {
        PerGameRow(overrideSet = systemLanguage != null, onReset = { onSystemLanguage(null) }) {
            SettingViews.SettingSelectionItem(
                title = (if (systemLanguage != null) "• " else "") + stringResource(R.string.system_language),
                description = stringResource(R.string.desc_system_language),
                selectedValue = systemLanguage ?: globalLanguage,
                options = SystemLanguage.entries,
                getDisplayText = { lang -> systemLanguageLabel(lang) },
                onOptionSelected = onSystemLanguage
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = regionCode != null, onReset = { onRegionCode(null) }) {
            SettingViews.SettingSelectionItem(
                title = (if (regionCode != null) "• " else "") + stringResource(R.string.region),
                description = stringResource(R.string.desc_region),
                selectedValue = regionCode ?: globalRegion,
                options = RegionCode.entries,
                getDisplayText = { region -> regionCodeLabel(region) },
                onOptionSelected = onRegionCode
            )
        }
    }

    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_system_behaviour)) {
        PerGameRow(overrideSet = vSyncMode != null, onReset = { onVSyncMode(null) }) {
            SettingViews.SettingSelectionItem(
                title = (if (vSyncMode != null) "• " else "") + stringResource(R.string.vsync),
                description = stringResource(R.string.desc_vsync),
                selectedValue = vSyncMode ?: global.vSyncMode,
                options = VSyncMode.entries,
                getDisplayText = { mode -> vSyncModeLabel(mode) },
                onOptionSelected = onVSyncMode
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = memoryConfiguration != null, onReset = { onMemoryConfiguration(null) }) {
            SettingViews.SettingSelectionItem(
                title = (if (memoryConfiguration != null) "• " else "") + stringResource(R.string.dram_size),
                description = stringResource(R.string.desc_dram_size),
                selectedValue = memoryConfiguration ?: global.memoryConfiguration,
                options = MemoryConfiguration.entries,
                getDisplayText = { configuration -> memoryConfigurationLabel(configuration) },
                onOptionSelected = onMemoryConfiguration
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = enableFsIntegrityChecks != null, onReset = { onEnableFsIntegrityChecks(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (enableFsIntegrityChecks != null) "• " else "") + stringResource(R.string.fs_integrity_check),
                description = stringResource(R.string.desc_fs_integrity_check),
                isChecked = enableFsIntegrityChecks ?: global.enableFsIntegrityChecks,
                onCheckedChange = { newValue -> onEnableFsIntegrityChecks(newValue) }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = ignoreMissingServices != null, onReset = { onIgnoreMissingServices(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (ignoreMissingServices != null) "• " else "") + stringResource(R.string.ignore_missing_services),
                description = stringResource(R.string.desc_ignore_missing_services),
                isChecked = ignoreMissingServices ?: global.ignoreMissingServices,
                onCheckedChange = { newValue -> onIgnoreMissingServices(newValue) }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = enablePerformanceMode != null, onReset = { onEnablePerformanceMode(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (enablePerformanceMode != null) "• " else "") + stringResource(R.string.performance_mode),
                description = stringResource(R.string.desc_performance_mode),
                isChecked = enablePerformanceMode ?: global.enablePerformanceMode,
                onCheckedChange = { newValue -> onEnablePerformanceMode(newValue) }
            )
        }
    }
}

// --- Graphics tab ---
@Composable
private fun GraphicsTab(
    global: QuickSettings,
    resScale: Float?, onResScale: (Float?) -> Unit,
    maxAnisotropy: Float?, onMaxAnisotropy: (Float?) -> Unit,
    disableThreadedRendering: Boolean?, onDisableThreadedRendering: (Boolean?) -> Unit,
    aspectRatio: QuickSettings.AspectRatio?, onAspectRatio: (QuickSettings.AspectRatio?) -> Unit,
    enableShaderCache: Boolean?, onEnableShaderCache: (Boolean?) -> Unit,
    enableTextureRecompression: Boolean?, onEnableTextureRecompression: (Boolean?) -> Unit,
    enableMacroHLE: Boolean?, onEnableMacroHLE: (Boolean?) -> Unit
) {
    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_rendering)) {
        PerGameRow(overrideSet = resScale != null, onReset = { onResScale(null) }) {
            SettingViews.SettingSelectionItem(
                title = (if (resScale != null) "• " else "") + stringResource(R.string.setting_resolution),
                description = stringResource(R.string.desc_resolution_scale),
                selectedValue = resScale ?: global.resScale,
                options = listOf(0.5f, 0.75f, 1f, 2f, 3f, 4f),
                getDisplayText = { scale -> resScaleLabel(scale) },
                onOptionSelected = onResScale
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = maxAnisotropy != null, onReset = { onMaxAnisotropy(null) }) {
            SettingViews.SettingSelectionItem(
                title = (if (maxAnisotropy != null) "• " else "") + stringResource(R.string.anisotropic_filtering),
                description = stringResource(R.string.desc_anisotropic_filtering),
                selectedValue = maxAnisotropy ?: global.maxAnisotropy,
                options = listOf(0.0f, 1.0f, 2.0f, 3.0f, 4.0f),
                getDisplayText = { anisotropy -> maxAnisotropyLabel(anisotropy) },
                onOptionSelected = onMaxAnisotropy
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = disableThreadedRendering != null, onReset = { onDisableThreadedRendering(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (disableThreadedRendering != null) "• " else "") + stringResource(R.string.disable_threaded_rendering),
                description = stringResource(R.string.desc_disable_threaded_rendering),
                isChecked = disableThreadedRendering ?: global.disableThreadedRendering,
                onCheckedChange = { newValue -> onDisableThreadedRendering(newValue) }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = aspectRatio != null, onReset = { onAspectRatio(null) }) {
            SettingViews.SettingSelectionItem(
                title = (if (aspectRatio != null) "• " else "") + stringResource(R.string.aspect_ratio),
                description = stringResource(R.string.desc_aspect_ratio),
                selectedValue = aspectRatio ?: global.aspectRatio,
                options = QuickSettings.AspectRatio.entries.toList(),
                getDisplayText = { ratio ->
                    when (ratio) {
                        QuickSettings.AspectRatio.Ratio16x9 -> "16:9"
                        QuickSettings.AspectRatio.Ratio4x3 -> "4:3"
                        QuickSettings.AspectRatio.Ratio21x9 -> "21:9"
                        QuickSettings.AspectRatio.Ratio16x10 -> "16:10"
                        QuickSettings.AspectRatio.Stretch -> stringResource(R.string.aspect_ratio_stretch)
                    }
                },
                onOptionSelected = onAspectRatio
            )
        }
    }

    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_post_processing)) {
        PerGameRow(overrideSet = enableShaderCache != null, onReset = { onEnableShaderCache(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (enableShaderCache != null) "• " else "") + stringResource(R.string.shader_cache),
                description = stringResource(R.string.desc_shader_cache),
                isChecked = enableShaderCache ?: global.enableShaderCache,
                onCheckedChange = { newValue -> onEnableShaderCache(newValue) }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = enableTextureRecompression != null, onReset = { onEnableTextureRecompression(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (enableTextureRecompression != null) "• " else "") + stringResource(R.string.texture_recompression),
                description = stringResource(R.string.desc_texture_recompression),
                isChecked = enableTextureRecompression ?: global.enableTextureRecompression,
                onCheckedChange = { newValue -> onEnableTextureRecompression(newValue) }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = enableMacroHLE != null, onReset = { onEnableMacroHLE(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (enableMacroHLE != null) "• " else "") + stringResource(R.string.macro_hle),
                description = stringResource(R.string.desc_macro_hle),
                isChecked = enableMacroHLE ?: global.enableMacroHLE,
                onCheckedChange = { newValue -> onEnableMacroHLE(newValue) }
            )
        }
    }
}

// --- CPU tab ---
@Composable
private fun CpuTab(
    global: QuickSettings,
    useNce: Boolean?, onUseNce: (Boolean?) -> Unit,
    enablePptc: Boolean?, onEnablePptc: (Boolean?) -> Unit,
    enableLowPowerPptc: Boolean?, onEnableLowPowerPptc: (Boolean?) -> Unit,
    enableJitCacheEviction: Boolean?, onEnableJitCacheEviction: (Boolean?) -> Unit,
    memoryManagerMode: MemoryManagerMode?, onMemoryManagerMode: (MemoryManagerMode?) -> Unit
) {
    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_cpu_emulation)) {
        PerGameRow(overrideSet = useNce != null, onReset = { onUseNce(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (useNce != null) "• " else "") + stringResource(R.string.nce_native_code_execution),
                description = stringResource(R.string.desc_nce),
                isChecked = useNce ?: global.useNce,
                onCheckedChange = { newValue -> onUseNce(newValue) }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = enablePptc != null, onReset = { onEnablePptc(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (enablePptc != null) "• " else "") + "PPTC",
                description = stringResource(R.string.desc_pptc),
                isChecked = enablePptc ?: global.enablePptc,
                onCheckedChange = { newValue -> onEnablePptc(newValue) }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = enableLowPowerPptc != null, onReset = { onEnableLowPowerPptc(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (enableLowPowerPptc != null) "• " else "") + stringResource(R.string.low_power_pptc),
                description = stringResource(R.string.desc_low_power_pptc),
                isChecked = enableLowPowerPptc ?: global.enableLowPowerPptc,
                onCheckedChange = { newValue -> onEnableLowPowerPptc(newValue) }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = enableJitCacheEviction != null, onReset = { onEnableJitCacheEviction(null) }) {
            SettingViews.SettingSwitchItem(
                title = (if (enableJitCacheEviction != null) "• " else "") + stringResource(R.string.jit_cache_eviction),
                description = stringResource(R.string.desc_jit_cache_eviction),
                isChecked = enableJitCacheEviction ?: global.enableJitCacheEviction,
                onCheckedChange = { newValue -> onEnableJitCacheEviction(newValue) }
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        PerGameRow(overrideSet = memoryManagerMode != null, onReset = { onMemoryManagerMode(null) }) {
            SettingViews.SettingSelectionItem(
                title = (if (memoryManagerMode != null) "• " else "") + stringResource(R.string.memory_manager_mode),
                description = stringResource(R.string.desc_memory_manager_mode),
                selectedValue = memoryManagerMode ?: global.memoryManagerMode,
                options = MemoryManagerMode.entries,
                getDisplayText = { mode -> memoryManagerModeLabel(mode) },
                onOptionSelected = onMemoryManagerMode
            )
        }
    }
}

// Value labels, matching the global settings screen.
@Composable
fun resScaleLabel(scale: Float): String {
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
fun maxAnisotropyLabel(anisotropy: Float): String {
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
fun memoryManagerModeLabel(mode: MemoryManagerMode): String {
    return when (mode) {
        MemoryManagerMode.SoftwarePageTable -> stringResource(R.string.memory_manager_software)
        MemoryManagerMode.HostMapped -> stringResource(R.string.memory_manager_host_fast)
        MemoryManagerMode.HostMappedUnsafe -> stringResource(R.string.memory_manager_host_unchecked)
    }
}

@Composable
fun memoryConfigurationLabel(configuration: MemoryConfiguration): String {
    return when (configuration) {
        MemoryConfiguration.MemoryConfiguration4GiB -> stringResource(R.string.dram_size_4gib)
        MemoryConfiguration.MemoryConfiguration6GiB -> stringResource(R.string.dram_size_6gib)
        MemoryConfiguration.MemoryConfiguration8GiB -> stringResource(R.string.dram_size_8gib)
        MemoryConfiguration.MemoryConfiguration10GiB -> stringResource(R.string.dram_size_10gib)
        MemoryConfiguration.MemoryConfiguration12GiB -> stringResource(R.string.dram_size_12gib)
    }
}

@Composable
fun vSyncModeLabel(mode: VSyncMode): String {
    return when (mode) {
        VSyncMode.Switch -> stringResource(R.string.vsync_switch)
        VSyncMode.Unbounded -> stringResource(R.string.vsync_unbounded)
    }
}

@Composable
fun systemLanguageLabel(language: SystemLanguage): String {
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
