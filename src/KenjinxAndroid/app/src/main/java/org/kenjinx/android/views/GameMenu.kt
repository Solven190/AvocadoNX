package org.kenjinx.android.views

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import kotlinx.coroutines.launch
import org.kenjinx.android.Icons as KenjinxIcons
import org.kenjinx.android.KenjinxNative
import org.kenjinx.android.R
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.viewmodels.QuickSettings
import org.kenjinx.android.viewmodels.QuickSettings.VirtualControllerPreset
import org.kenjinx.android.viewmodels.VSyncMode

class GameMenu {
    companion object {
        @Composable
        fun Drawer(
            mainViewModel: MainViewModel,
            drawerState: DrawerState,
            perfOverlayState: MutableState<Boolean>,
            showController: MutableState<Boolean>,
            vSyncMode: MutableState<VSyncMode>,
            enableMotion: MutableState<Boolean>,
            vcPreset: MutableState<VirtualControllerPreset>,
            onPerfOverlayChanged: () -> Unit,
            onExitGame: () -> Unit
        ) {
            val scope = rememberCoroutineScope()
            val gameTitle = mainViewModel.gameModel?.titleName ?: ""
            val perfBackground = remember { mutableStateOf(QuickSettings(mainViewModel.activity).perfOverlayBackground) }
            val perfPosition = remember { mutableStateOf(QuickSettings(mainViewModel.activity).perfOverlayPosition) }
            val perfShowFps = remember { mutableStateOf(QuickSettings(mainViewModel.activity).perfOverlayShowFps) }
            val perfShowFrametime = remember { mutableStateOf(QuickSettings(mainViewModel.activity).perfOverlayShowFrametime) }
            val perfShowAppMemory = remember { mutableStateOf(QuickSettings(mainViewModel.activity).perfOverlayShowAppMemory) }
            val perfShowSystemMemory = remember { mutableStateOf(QuickSettings(mainViewModel.activity).perfOverlayShowSystemMemory) }
            val perfShowBatteryTemp = remember { mutableStateOf(QuickSettings(mainViewModel.activity).perfOverlayShowBatteryTemp) }
            val perfTempUnit = remember { mutableStateOf(QuickSettings(mainViewModel.activity).perfOverlayBatteryTempUnit) }
            val perfShowBatteryInfo = remember { mutableStateOf(QuickSettings(mainViewModel.activity).perfOverlayShowBatteryInfo) }
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.85f)
                    .widthIn(max = 320.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (gameTitle.isBlank()) stringResource(R.string.game_menu_title) else gameTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.common_close)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    MenuSection(title = stringResource(R.string.game_menu_section_game)) {
                        ActionRow(
                            icon = Icons.Default.ExitToApp,
                            title = stringResource(R.string.game_menu_exit_game),
                            onClick = onExitGame
                        )
                    }

                    MenuSection(title = stringResource(R.string.game_menu_section_amiibo)) {
                        AmiiboSection(mainViewModel = mainViewModel)
                    }

                    MenuSection(title = stringResource(R.string.game_menu_perf_overlay)) {
                        PerfOverlaySection(
                            mainViewModel = mainViewModel,
                            perfOverlayState = perfOverlayState,
                            perfBackground = perfBackground,
                            perfPosition = perfPosition,
                            perfShowFps = perfShowFps,
                            perfShowFrametime = perfShowFrametime,
                            perfShowAppMemory = perfShowAppMemory,
                            perfShowSystemMemory = perfShowSystemMemory,
                            perfShowBatteryTemp = perfShowBatteryTemp,
                            perfTempUnit = perfTempUnit,
                            perfShowBatteryInfo = perfShowBatteryInfo,
                            onPerfOverlayChanged = onPerfOverlayChanged
                        )
                    }

                    MenuSection(title = stringResource(R.string.game_menu_section_display)) {
                        ToggleRow(
                            icon = KenjinxIcons.vSync(),
                            title = stringResource(R.string.game_menu_vsync),
                            checked = vSyncMode.value == VSyncMode.Switch,
                            onCheckedChange = { checked ->
                                vSyncMode.value = if (checked) VSyncMode.Switch else VSyncMode.Unbounded
                                KenjinxNative.graphicsRendererSetVsync(vSyncMode.value.ordinal)
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        LayoutRow(
                            mainViewModel = mainViewModel,
                            vcPreset = vcPreset
                        )
                    }

                    MenuSection(title = stringResource(R.string.game_menu_section_controls)) {
                        ToggleRow(
                            icon = KenjinxIcons.videoGame(),
                            title = stringResource(R.string.game_menu_virtual_controller),
                            checked = showController.value,
                            onCheckedChange = { checked ->
                                showController.value = checked
                                KenjinxNative.inputReleaseTouchPoint()
                                mainViewModel.controller?.setVisible(checked)
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        ToggleRow(
                            icon = KenjinxIcons.motionSensor(),
                            title = stringResource(R.string.game_menu_motion_sensor),
                            checked = enableMotion.value,
                            onCheckedChange = { checked ->
                                enableMotion.value = checked
                                val settings = QuickSettings(mainViewModel.activity)
                                settings.enableMotion = checked
                                settings.save()
                                if (checked)
                                    mainViewModel.motionSensorManager?.register()
                                else
                                    mainViewModel.motionSensorManager?.unregister()
                            }
                        )
                    }

                }
            }
        }

        @Composable
        private fun MenuSection(title: String, content: @Composable () -> Unit) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
            )
            content()
        }

        @Composable
        private fun PerfOverlaySection(
            mainViewModel: MainViewModel,
            perfOverlayState: MutableState<Boolean>,
            perfBackground: MutableState<Boolean>,
            perfPosition: MutableState<QuickSettings.PerfOverlayPosition>,
            perfShowFps: MutableState<Boolean>,
            perfShowFrametime: MutableState<Boolean>,
            perfShowAppMemory: MutableState<Boolean>,
            perfShowSystemMemory: MutableState<Boolean>,
            perfShowBatteryTemp: MutableState<Boolean>,
            perfTempUnit: MutableState<QuickSettings.BatteryTempUnit>,
            perfShowBatteryInfo: MutableState<Boolean>,
            onPerfOverlayChanged: () -> Unit
        ) {
            fun saveAndRefresh(update: QuickSettings.() -> Unit) {
                QuickSettings(mainViewModel.activity).apply {
                    update()
                    save()
                }
                onPerfOverlayChanged()
            }
            ToggleRow(
                icon = KenjinxIcons.barChart(),
                title = stringResource(R.string.perf_overlay_enable),
                checked = perfOverlayState.value,
                onCheckedChange = { checked ->
                    perfOverlayState.value = checked
                    saveAndRefresh { showPerfOverlay = checked }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ToggleRow(
                icon = Icons.Default.Layers,
                title = stringResource(R.string.perf_overlay_background),
                checked = perfBackground.value,
                onCheckedChange = { checked ->
                    perfBackground.value = checked
                    saveAndRefresh { perfOverlayBackground = checked }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SelectionRow(
                icon = Icons.Default.Place,
                title = stringResource(R.string.perf_overlay_position),
                currentLabel = perfPositionLabel(perfPosition.value),
                options = QuickSettings.PerfOverlayPosition.entries,
                getDisplayText = { pos -> perfPositionLabel(pos) },
                onOptionSelected = { pos ->
                    perfPosition.value = pos
                    saveAndRefresh { perfOverlayPosition = pos }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ToggleRow(
                icon = KenjinxIcons.barChart(),
                title = stringResource(R.string.perf_overlay_show_fps),
                checked = perfShowFps.value,
                onCheckedChange = { checked ->
                    perfShowFps.value = checked
                    saveAndRefresh { perfOverlayShowFps = checked }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ToggleRow(
                icon = Icons.Default.Timer,
                title = stringResource(R.string.perf_overlay_show_frametime),
                checked = perfShowFrametime.value,
                onCheckedChange = { checked ->
                    perfShowFrametime.value = checked
                    saveAndRefresh { perfOverlayShowFrametime = checked }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ToggleRow(
                icon = Icons.Default.Memory,
                title = stringResource(R.string.perf_overlay_show_app_memory),
                checked = perfShowAppMemory.value,
                onCheckedChange = { checked ->
                    perfShowAppMemory.value = checked
                    saveAndRefresh { perfOverlayShowAppMemory = checked }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ToggleRow(
                icon = Icons.Default.Storage,
                title = stringResource(R.string.perf_overlay_show_system_memory),
                checked = perfShowSystemMemory.value,
                onCheckedChange = { checked ->
                    perfShowSystemMemory.value = checked
                    saveAndRefresh { perfOverlayShowSystemMemory = checked }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ToggleRow(
                icon = Icons.Default.Whatshot,
                title = stringResource(R.string.perf_overlay_show_battery_temp),
                checked = perfShowBatteryTemp.value,
                onCheckedChange = { checked ->
                    perfShowBatteryTemp.value = checked
                    saveAndRefresh { perfOverlayShowBatteryTemp = checked }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SelectionRow(
                icon = Icons.Default.Whatshot,
                title = stringResource(R.string.perf_overlay_battery_temp_units),
                currentLabel = tempUnitLabel(perfTempUnit.value),
                options = QuickSettings.BatteryTempUnit.entries,
                getDisplayText = { unit -> tempUnitLabel(unit) },
                onOptionSelected = { unit ->
                    perfTempUnit.value = unit
                    saveAndRefresh { perfOverlayBatteryTempUnit = unit }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ToggleRow(
                icon = Icons.Default.BatteryFull,
                title = stringResource(R.string.perf_overlay_show_battery_info),
                checked = perfShowBatteryInfo.value,
                onCheckedChange = { checked ->
                    perfShowBatteryInfo.value = checked
                    saveAndRefresh { perfOverlayShowBatteryInfo = checked }
                }
            )
        }

        @Composable
        @Composable
        private fun perfPositionLabel(position: QuickSettings.PerfOverlayPosition): String {
            return when (position) {
                QuickSettings.PerfOverlayPosition.TopLeft -> stringResource(R.string.perf_overlay_position_top_left)
                QuickSettings.PerfOverlayPosition.TopCenter -> stringResource(R.string.perf_overlay_position_top_center)
                QuickSettings.PerfOverlayPosition.TopRight -> stringResource(R.string.perf_overlay_position_top_right)
                QuickSettings.PerfOverlayPosition.BottomLeft -> stringResource(R.string.perf_overlay_position_bottom_left)
                QuickSettings.PerfOverlayPosition.BottomCenter -> stringResource(R.string.perf_overlay_position_bottom_center)
                QuickSettings.PerfOverlayPosition.BottomRight -> stringResource(R.string.perf_overlay_position_bottom_right)
            }
        }

        @Composable
        @Composable
        private fun tempUnitLabel(unit: QuickSettings.BatteryTempUnit): String {
            return when (unit) {
                QuickSettings.BatteryTempUnit.Celsius -> stringResource(R.string.perf_overlay_temp_celsius)
                QuickSettings.BatteryTempUnit.Fahrenheit -> stringResource(R.string.perf_overlay_temp_fahrenheit)
            }
        }

        @Composable
        private fun <T> SelectionRow(
            icon: ImageVector,
            title: String,
            currentLabel: String,
            options: List<T>,
            getDisplayText: @Composable (T) -> String,
            onOptionSelected: (T) -> Unit
        ) {
            var expanded by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = title,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                )
                Text(
                    text = currentLabel,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                IconButton(onClick = { expanded = true }) {
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = title
                    )
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    options.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(text = getDisplayText(option)) },
                            onClick = {
                                expanded = false
                                onOptionSelected(option)
                            }
                        )
                    }
                }
            }
        }

        @Composable
        private fun ToggleRow(
            icon: ImageVector,
            title: String,
            checked: Boolean,
            onCheckedChange: (Boolean) -> Unit
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = title,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                )
                Switch(checked = checked, onCheckedChange = onCheckedChange)
            }
        }

        @Composable
        private fun ActionRow(
            icon: ImageVector,
            title: String,
            onClick: () -> Unit
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = title,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                )
            }
        }

        @Composable
        private fun LayoutRow(
            mainViewModel: MainViewModel,
            vcPreset: MutableState<VirtualControllerPreset>
        ) {
            SelectionRow(
                icon = Icons.Default.Tune,
                title = stringResource(R.string.game_menu_controller_layout),
                currentLabel = presetLabel(vcPreset.value),
                options = VirtualControllerPreset.entries,
                getDisplayText = { preset -> presetLabel(preset) },
                onOptionSelected = { preset ->
                    vcPreset.value = preset
                    val qs = QuickSettings(mainViewModel.activity)
                    qs.virtualControllerPreset = preset
                    qs.save()
                }
            )
        }

        @Composable
        @Composable
        private fun presetLabel(preset: VirtualControllerPreset): String {
            return when (preset) {
                VirtualControllerPreset.Default -> stringResource(R.string.controller_layout_default)
                VirtualControllerPreset.Layout2 -> stringResource(R.string.controller_layout_2)
                VirtualControllerPreset.Layout3 -> stringResource(R.string.controller_layout_3)
                VirtualControllerPreset.Layout4 -> stringResource(R.string.controller_layout_4)
                VirtualControllerPreset.Layout5 -> stringResource(R.string.controller_layout_5)
                VirtualControllerPreset.Layout6 -> stringResource(R.string.controller_layout_6)
                VirtualControllerPreset.Layout7 -> stringResource(R.string.controller_layout_7)
            }
        }

        @Composable
        private fun AmiiboSection(mainViewModel: MainViewModel) {
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AmiiboSlotButton(mainViewModel = mainViewModel, slot = 1)
                    AmiiboSlotButton(mainViewModel = mainViewModel, slot = 2)
                    AmiiboSlotButton(mainViewModel = mainViewModel, slot = 3)
                }
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AmiiboSlotButton(mainViewModel = mainViewModel, slot = 4)
                    AmiiboSlotButton(mainViewModel = mainViewModel, slot = 5)
                    OutlinedButton(onClick = {
                        KenjinxNative.amiiboClear()
                        Toast.makeText(
                            mainViewModel.activity,
                            mainViewModel.activity.getString(R.string.amiibo_cleared),
                            Toast.LENGTH_SHORT
                        ).show()
                    }) { Text(stringResource(R.string.game_amiibo_clear)) }
                }
            }
        }

        @Composable
        private fun AmiiboSlotButton(mainViewModel: MainViewModel, slot: Int) {
            androidx.compose.material3.Button(onClick = { loadAmiiboSlot(mainViewModel, slot) }) {
                Text(text = amiiboSlotLabel(mainViewModel, slot))
            }
        }

        @Composable
        private fun amiiboSlotLabel(mainViewModel: MainViewModel, slot: Int): String {
            val qs = QuickSettings(mainViewModel.activity)
            val name = when (slot) {
                1 -> qs.amiibo1Name
                2 -> qs.amiibo2Name
                3 -> qs.amiibo3Name
                4 -> qs.amiibo4Name
                else -> qs.amiibo5Name
            }
            return if (name.isNullOrBlank()) stringResource(R.string.amiibo_slot, slot) else name
        }

        private fun loadAmiiboSlot(mainViewModel: MainViewModel, slot: Int) {
            val activity = mainViewModel.activity
            val qs = QuickSettings(activity)
            val uri = when (slot) {
                1 -> qs.amiibo1Uri
                2 -> qs.amiibo2Uri
                3 -> qs.amiibo3Uri
                4 -> qs.amiibo4Uri
                else -> qs.amiibo5Uri
            }
            val nameRes = when (slot) {
                1 -> R.string.amiibo_slot_1
                2 -> R.string.amiibo_slot_2
                3 -> R.string.amiibo_slot_3
                4 -> R.string.amiibo_slot_4
                else -> R.string.amiibo_slot_5
            }
            val emptyRes = when (slot) {
                1 -> R.string.amiibo_slot_1_empty
                2 -> R.string.amiibo_slot_2_empty
                3 -> R.string.amiibo_slot_3_empty
                4 -> R.string.amiibo_slot_4_empty
                else -> R.string.amiibo_slot_5_empty
            }
            val name = when (slot) {
                1 -> qs.amiibo1Name
                2 -> qs.amiibo2Name
                3 -> qs.amiibo3Name
                4 -> qs.amiibo4Name
                else -> qs.amiibo5Name
            } ?: activity.getString(nameRes)
            if (uri.isNullOrEmpty()) {
                Toast.makeText(activity, activity.getString(emptyRes), Toast.LENGTH_SHORT).show()
                return
            }
            try {
                val bytes = activity.contentResolver.openInputStream(uri.toUri())?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    val ok = KenjinxNative.amiiboLoadBin(bytes, bytes.size)
                    if (ok) Toast.makeText(activity, activity.getString(R.string.loaded_name, name), Toast.LENGTH_SHORT).show()
                    else Toast.makeText(activity, activity.getString(R.string.amiibo_load_failed), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(activity, activity.getString(R.string.amiibo_file_not_readable), Toast.LENGTH_SHORT).show()
                }
            } catch (t: Throwable) {
                Toast.makeText(activity, activity.getString(R.string.error_with_message, t.message), Toast.LENGTH_SHORT).show()
            }
        }
    }
}
