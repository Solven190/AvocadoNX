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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.kenjinx.android.R
import org.kenjinx.android.viewmodels.MemoryConfiguration
import org.kenjinx.android.viewmodels.MemoryManagerMode
import org.kenjinx.android.viewmodels.PerGameSettings
import org.kenjinx.android.viewmodels.PerGameSettingsStore
import org.kenjinx.android.viewmodels.QuickSettings
import org.kenjinx.android.viewmodels.VSyncMode

// Per-game settings screen, laid out like the general settings screen:
// the same sections and the same rows. Each setting is either an
// explicit value or null (use the global setting); the global value is
// shown next to it.
@Composable
fun PerGameSettingsDialog(
    titleId: String,
    gameTitle: String?,
    activity: Activity,
    onDismiss: () -> Unit
) {
    val global = remember { QuickSettings(activity) }
    val initial = remember { PerGameSettingsStore.load(activity, titleId) }

    var resScale by remember { mutableStateOf(initial.resScale) }
    var memoryManagerMode by remember { mutableStateOf(initial.memoryManagerMode) }
    var useNce by remember { mutableStateOf(initial.useNce) }
    var memoryConfiguration by remember { mutableStateOf(initial.memoryConfiguration) }
    var enableJitCacheEviction by remember { mutableStateOf(initial.enableJitCacheEviction) }
    var enableDocked by remember { mutableStateOf(initial.enableDocked) }
    var vSyncMode by remember { mutableStateOf(initial.vSyncMode) }

    val useGlobal = stringResource(R.string.per_game_use_global)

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
                                    memoryManagerMode = memoryManagerMode,
                                    useNce = useNce,
                                    memoryConfiguration = memoryConfiguration,
                                    enableJitCacheEviction = enableJitCacheEviction,
                                    enableDocked = enableDocked,
                                    vSyncMode = vSyncMode
                                )
                            )
                            onDismiss()
                        }) { Text(stringResource(R.string.common_save)) }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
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
                            onOptionSelected = { scale -> resScale = scale }
                        )
                    }

                    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_cpu_emulation)) {
                        SettingViews.SettingSelectionItem(
                            title = stringResource(R.string.nce_native_code_execution),
                            description = stringResource(R.string.desc_nce),
                            selectedValue = useNce,
                            options = listOf(null, true, false),
                            getDisplayText = { value ->
                                if (value == null) "$useGlobal (${boolLabel(global.useNce)})"
                                else boolLabel(value)
                            },
                            onOptionSelected = { value -> useNce = value }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        SettingViews.SettingSelectionItem(
                            title = stringResource(R.string.jit_cache_eviction),
                            description = stringResource(R.string.desc_jit_cache_eviction),
                            selectedValue = enableJitCacheEviction,
                            options = listOf(null, true, false),
                            getDisplayText = { value ->
                                if (value == null) "$useGlobal (${boolLabel(global.enableJitCacheEviction)})"
                                else boolLabel(value)
                            },
                            onOptionSelected = { value -> enableJitCacheEviction = value }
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
                            onOptionSelected = { mode -> memoryManagerMode = mode }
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
                            onOptionSelected = { mode -> vSyncMode = mode }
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
                            onOptionSelected = { configuration -> memoryConfiguration = configuration }
                        )
                    }

                    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_hardware_input)) {
                        SettingViews.SettingSelectionItem(
                            title = stringResource(R.string.docked_mode),
                            description = stringResource(R.string.desc_docked_mode),
                            selectedValue = enableDocked,
                            options = listOf(null, true, false),
                            getDisplayText = { value ->
                                if (value == null) "$useGlobal (${boolLabel(global.enableDocked)})"
                                else boolLabel(value)
                            },
                            onOptionSelected = { value -> enableDocked = value }
                        )
                    }
                }
            }
        }
    }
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
private fun boolLabel(value: Boolean): String {
    return if (value) stringResource(R.string.per_game_on)
    else stringResource(R.string.per_game_off)
}
