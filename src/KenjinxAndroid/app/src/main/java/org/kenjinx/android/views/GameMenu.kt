package org.kenjinx.android.views

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.net.toUri
import org.kenjinx.android.Icons as KenjinxIcons
import org.kenjinx.android.KenjinxNative
import org.kenjinx.android.R
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.viewmodels.PerGameSettingsStore
import org.kenjinx.android.viewmodels.QuickSettings
import org.kenjinx.android.viewmodels.QuickSettings.VirtualControllerPreset
import org.kenjinx.android.viewmodels.VSyncMode

class GameMenu {
    companion object {
        @Composable
        fun MenuPanel(
            mainViewModel: MainViewModel,
            perfOverlayState: MutableState<Boolean>,
            showController: MutableState<Boolean>,
            vSyncMode: MutableState<VSyncMode>,
            enableMotion: MutableState<Boolean>,
            vcPreset: MutableState<VirtualControllerPreset>,
            onPerfOverlayChanged: () -> Unit,
            onClose: () -> Unit,
            onExitGame: () -> Unit
        ) {
            val gameTitle = mainViewModel.gameModel?.titleName ?: ""
            val qs = remember { QuickSettings(mainViewModel.activity) }
            val perfBackground = remember { mutableStateOf(qs.perfOverlayBackground) }
            val perfPosition = remember { mutableStateOf(qs.perfOverlayPosition) }
            val perfLayout = remember { mutableStateOf(qs.perfOverlayLayout) }
            val perfShowFps = remember { mutableStateOf(qs.perfOverlayShowFps) }
            val perfShowFrametime = remember { mutableStateOf(qs.perfOverlayShowFrametime) }
            val perfShowSystemMemory = remember { mutableStateOf(qs.perfOverlayShowSystemMemory) }
            val perfShowBatteryTemp = remember { mutableStateOf(qs.perfOverlayShowBatteryTemp) }
            val perfTempUnit = remember { mutableStateOf(qs.perfOverlayBatteryTempUnit) }
            val perfShowBatteryInfo = remember { mutableStateOf(qs.perfOverlayShowBatteryInfo) }
            var selectedSection by remember { mutableStateOf(MenuSection.Game) }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(end = 16.dp, top = 16.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(min = 300.dp, max = 420.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        // Game header
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.30f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                        ) {
                            Text(
                                text = if (gameTitle.isBlank()) stringResource(R.string.game_menu_title) else gameTitle,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = sectionTitle(selectedSection),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        when (selectedSection) {
                            MenuSection.Game -> {
                                MenuActionButton(
                                    icon = Icons.Default.ExitToApp,
                                    title = stringResource(R.string.game_menu_exit_game),
                                    onClick = onExitGame
                                )
                            }
                            MenuSection.Amiibo -> {
                                SectionCard {
                                    AmiiboSection(mainViewModel = mainViewModel)
                                }
                            }
                            MenuSection.Display -> {
                                SectionCard {
                                    ToggleRow(
                                        icon = KenjinxIcons.vSync(),
                                        title = stringResource(R.string.game_menu_vsync),
                                        checked = vSyncMode.value == VSyncMode.Switch,
                                        onCheckedChange = { checked ->
                                            val mode = if (checked) VSyncMode.Switch else VSyncMode.Unbounded
                                            vSyncMode.value = mode
                                            KenjinxNative.graphicsRendererSetVsync(mode.ordinal)
                                            val titleId = mainViewModel.gameModel?.titleId
                                            if (!titleId.isNullOrEmpty()) {
                                                val stored = PerGameSettingsStore.load(mainViewModel.activity, titleId)
                                                stored.vSyncMode = mode
                                                PerGameSettingsStore.save(mainViewModel.activity, titleId, stored)
                                                if (PerGameSettingsStore.activeTitleId == titleId) {
                                                    PerGameSettingsStore.active?.vSyncMode = mode
                                                }
                                            }
                                        }
                                    )
                                    LayoutRow(
                                        mainViewModel = mainViewModel,
                                        vcPreset = vcPreset
                                    )
                                }
                            }
                            MenuSection.Controls -> {
                                SectionCard {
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
                            MenuSection.Overlay -> {
                                SectionCard(label = stringResource(R.string.perf_overlay_section_customization)) {
                                    PerfOverlaySection(
                                        mainViewModel = mainViewModel,
                                        perfOverlayState = perfOverlayState,
                                        perfBackground = perfBackground,
                                        perfPosition = perfPosition,
                                        perfLayout = perfLayout,
                                        onPerfOverlayChanged = onPerfOverlayChanged
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                SectionCard(label = stringResource(R.string.perf_overlay_section_visibility)) {
                                    PerfOverlayVisibilitySection(
                                        mainViewModel = mainViewModel,
                                        perfShowFps = perfShowFps,
                                        perfShowFrametime = perfShowFrametime,
                                        perfShowSystemMemory = perfShowSystemMemory,
                                        perfShowBatteryTemp = perfShowBatteryTemp,
                                        perfTempUnit = perfTempUnit,
                                        perfShowBatteryInfo = perfShowBatteryInfo,
                                        onPerfOverlayChanged = onPerfOverlayChanged
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(74.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        RailButton(
                            icon = Icons.Default.ExitToApp,
                            label = stringResource(R.string.game_menu_section_game),
                            selected = selectedSection == MenuSection.Game,
                            onClick = { selectedSection = MenuSection.Game }
                        )
                        RailButton(
                            icon = Icons.Default.Star,
                            label = stringResource(R.string.game_menu_section_amiibo),
                            selected = selectedSection == MenuSection.Amiibo,
                            onClick = { selectedSection = MenuSection.Amiibo }
                        )
                        RailButton(
                            icon = Icons.Default.Tune,
                            label = stringResource(R.string.game_menu_section_display),
                            selected = selectedSection == MenuSection.Display,
                            onClick = { selectedSection = MenuSection.Display }
                        )
                        RailButton(
                            icon = KenjinxIcons.videoGame(),
                            label = stringResource(R.string.game_menu_section_controls),
                            selected = selectedSection == MenuSection.Controls,
                            onClick = { selectedSection = MenuSection.Controls }
                        )
                        RailButton(
                            icon = KenjinxIcons.barChart(),
                            label = stringResource(R.string.game_menu_perf_overlay),
                            selected = selectedSection == MenuSection.Overlay,
                            onClick = { selectedSection = MenuSection.Overlay }
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        RailButton(
                            icon = Icons.Default.Close,
                            label = stringResource(R.string.common_close),
                            selected = false,
                            destructive = true,
                            onClick = onClose
                        )
                    }
                }
            }
        }

        private enum class MenuSection {
            Game, Amiibo, Display, Controls, Overlay
        }

        @Composable
        private fun RailButton(
            icon: ImageVector,
            label: String,
            selected: Boolean,
            onClick: () -> Unit,
            destructive: Boolean = false
        ) {
            Surface(
                modifier = Modifier.clickable(onClick = onClick),
                shape = RoundedCornerShape(18.dp),
                color = when {
                    destructive -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                    selected -> MaterialTheme.colorScheme.primaryContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.32f)
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        destructive -> MaterialTheme.colorScheme.error.copy(alpha = 0.22f)
                        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.52f)
                    }
                )
            ) {
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = when {
                            destructive -> MaterialTheme.colorScheme.error
                            selected -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        @Composable
        private fun SectionCard(
            label: String? = null,
            content: @Composable ColumnScope.() -> Unit
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (label != null) {
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    content()
                }
            }
        }

        @Composable
        private fun MenuActionButton(
            icon: ImageVector,
            title: String,
            onClick: () -> Unit
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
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
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
        }

        @Composable
        private fun sectionTitle(section: MenuSection): String {
            return when (section) {
                MenuSection.Game -> stringResource(R.string.game_menu_section_game)
                MenuSection.Amiibo -> stringResource(R.string.game_menu_section_amiibo)
                MenuSection.Overlay -> stringResource(R.string.game_menu_perf_overlay)
                MenuSection.Display -> stringResource(R.string.game_menu_section_display)
                MenuSection.Controls -> stringResource(R.string.game_menu_section_controls)
            }
        }

        @Composable
        private fun PerfOverlaySection(
            mainViewModel: MainViewModel,
            perfOverlayState: MutableState<Boolean>,
            perfBackground: MutableState<Boolean>,
            perfPosition: MutableState<QuickSettings.PerfOverlayPosition>,
            perfLayout: MutableState<QuickSettings.PerfOverlayLayout>,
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
            ToggleRow(
                icon = Icons.Default.Layers,
                title = stringResource(R.string.perf_overlay_background),
                checked = perfBackground.value,
                onCheckedChange = { checked ->
                    perfBackground.value = checked
                    saveAndRefresh { perfOverlayBackground = checked }
                }
            )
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
            SelectionRow(
                icon = Icons.Default.Tune,
                title = stringResource(R.string.perf_overlay_layout),
                currentLabel = perfLayoutLabel(perfLayout.value),
                options = QuickSettings.PerfOverlayLayout.entries,
                getDisplayText = { layout -> perfLayoutLabel(layout) },
                onOptionSelected = { layout ->
                    perfLayout.value = layout
                    saveAndRefresh { perfOverlayLayout = layout }
                }
            )
        }

        @Composable
        private fun PerfOverlayVisibilitySection(
            mainViewModel: MainViewModel,
            perfShowFps: MutableState<Boolean>,
            perfShowFrametime: MutableState<Boolean>,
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
                icon = Icons.Outlined.Speed,
                title = stringResource(R.string.perf_overlay_show_fps),
                checked = perfShowFps.value,
                onCheckedChange = { checked ->
                    perfShowFps.value = checked
                    saveAndRefresh { perfOverlayShowFps = checked }
                }
            )
            ToggleRow(
                icon = Icons.Default.Timer,
                title = stringResource(R.string.perf_overlay_show_frametime),
                checked = perfShowFrametime.value,
                onCheckedChange = { checked ->
                    perfShowFrametime.value = checked
                    saveAndRefresh { perfOverlayShowFrametime = checked }
                }
            )
            ToggleRow(
                icon = Icons.Default.Storage,
                title = stringResource(R.string.perf_overlay_show_system_memory),
                checked = perfShowSystemMemory.value,
                onCheckedChange = { checked ->
                    perfShowSystemMemory.value = checked
                    saveAndRefresh { perfOverlayShowSystemMemory = checked }
                }
            )
            ToggleRow(
                icon = Icons.Default.Whatshot,
                title = stringResource(R.string.perf_overlay_show_battery_temp),
                checked = perfShowBatteryTemp.value,
                onCheckedChange = { checked ->
                    perfShowBatteryTemp.value = checked
                    saveAndRefresh { perfOverlayShowBatteryTemp = checked }
                }
            )
            SelectionRow(
                icon = Icons.Default.Thermostat,
                title = stringResource(R.string.perf_overlay_battery_temp_units),
                currentLabel = tempUnitLabel(perfTempUnit.value),
                options = QuickSettings.BatteryTempUnit.entries,
                getDisplayText = { unit -> tempUnitLabel(unit) },
                onOptionSelected = { unit ->
                    perfTempUnit.value = unit
                    saveAndRefresh { perfOverlayBatteryTempUnit = unit }
                }
            )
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
        private fun tempUnitLabel(unit: QuickSettings.BatteryTempUnit): String {
            return when (unit) {
                QuickSettings.BatteryTempUnit.Celsius -> stringResource(R.string.perf_overlay_temp_celsius)
                QuickSettings.BatteryTempUnit.Fahrenheit -> stringResource(R.string.perf_overlay_temp_fahrenheit)
            }
        }

        @Composable
        private fun perfLayoutLabel(layout: QuickSettings.PerfOverlayLayout): String {
            return when (layout) {
                QuickSettings.PerfOverlayLayout.Vertical -> stringResource(R.string.perf_overlay_layout_vertical)
                QuickSettings.PerfOverlayLayout.Horizontal -> stringResource(R.string.perf_overlay_layout_horizontal)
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
            var showDialog by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDialog = true }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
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
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
            if (showDialog) {
                Dialog(onDismissRequest = { showDialog = false }) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                        ) {
                            Text(
                                text = title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 400.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                options.forEach { option ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onOptionSelected(option)
                                                showDialog = false
                                            }
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = getDisplayText(option) == currentLabel,
                                            onClick = null,
                                            modifier = Modifier.padding(end = 12.dp)
                                        )
                                        Text(
                                            text = getDisplayText(option),
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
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
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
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
