package org.kenjinx.android.views

import org.kenjinx.android.R

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import org.kenjinx.android.GameController
import org.kenjinx.android.GameController2
import org.kenjinx.android.GameController3
import org.kenjinx.android.GameController4
import org.kenjinx.android.GameController5
import org.kenjinx.android.GameController6
import org.kenjinx.android.input.melo.GameControllerMelo
import org.kenjinx.android.GameHost
import org.kenjinx.android.MainActivity
import org.kenjinx.android.KenjinxNative
import kotlinx.coroutines.launch
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.viewmodels.QuickSettings
import org.kenjinx.android.viewmodels.VSyncMode
import org.kenjinx.android.widgets.SimpleAlertDialog
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalConfiguration
import org.kenjinx.android.viewmodels.QuickSettings.VirtualControllerPreset
import androidx.compose.ui.res.stringResource


class GameViews {
    companion object {
        @Composable
        fun Main() {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Black
            ) {
                GameView(mainViewModel = MainActivity.mainViewModel!!)
            }
        }

        @Composable
        fun GameView(mainViewModel: MainViewModel) {
            val cfg = LocalConfiguration.current
            val isLandscape = cfg.screenWidthDp >= cfg.screenHeightDp
            val isLarge = (cfg.smallestScreenWidthDp >= 600) || (cfg.screenWidthDp >= 900)

            // Setting from the preferences (read at game start)
            val stretch = QuickSettings.forGameplay(mainViewModel.activity).stretchToFullscreen

            // Standard aspect ratio (Switch 16:9). If you want to read the aspect ratio dynamically from the renderer later,
            // you can update gameAspect here at runtime.
            val gameAspect = 16f / 9f

            if (stretch) {
                // Stretch to full screen (no letterboxing), anchored at the top
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .align(Alignment.TopCenter),
                        factory = { context -> GameHost(context, mainViewModel) }
                    )
                    GameOverlay(mainViewModel)
                }
            } else {
                // Maintain letterboxing, but fix the top edge. Phones: smart-fit,
                // Tablets/Foldables in Landscape: force fitWidth (as requested).
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val containerAspect = maxWidth.value / maxHeight.value

                    val useFitWidth =
                        if (isLandscape && isLarge) true
                        else containerAspect < gameAspect

                    val fitModifier =
                        if (useFitWidth) {
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(gameAspect)
                                .align(Alignment.TopCenter)
                        } else {
                            Modifier
                                .fillMaxHeight()
                                .aspectRatio(gameAspect)
                                .align(Alignment.TopCenter)
                        }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AndroidView(
                            modifier = fitModifier,
                            factory = { context -> GameHost(context, mainViewModel) }
                        )
                        GameOverlay(mainViewModel)
                    }
                }
            }
        }


        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun GameOverlay(mainViewModel: MainViewModel) {
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            val perfOverlayState = remember { mutableStateOf(QuickSettings(mainViewModel.activity).showPerfOverlay) }
            val showController = remember { mutableStateOf(QuickSettings(mainViewModel.activity).useVirtualController) }
            val vSyncMode = remember { mutableStateOf(QuickSettings.forGameplay(mainViewModel.activity).vSyncMode) }
            val enableMotion = remember { mutableStateOf(QuickSettings(mainViewModel.activity).enableMotion) }
            val vcPreset = remember { mutableStateOf(QuickSettings(mainViewModel.activity).virtualControllerPreset) }
            val perfOverlayVersion = remember { mutableIntStateOf(0) }
            val showLoading = remember { mutableStateOf(true) }
            val progressValue = remember { mutableFloatStateOf(0.0f) }
            val loadingText = stringResource(R.string.dialog_loading)
            val progress = remember { mutableStateOf(loadingText) }
            val showBackNotice = remember { mutableStateOf(false) }

            // Back closes the drawer when it is open; the exit dialog only fires when closed.
            BackHandler(enabled = drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }

            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    GameMenu.Drawer(
                        mainViewModel = mainViewModel,
                        drawerState = drawerState,
                        perfOverlayState = perfOverlayState,
                        showController = showController,
                        vSyncMode = vSyncMode,
                        enableMotion = enableMotion,
                        vcPreset = vcPreset,
                        onPerfOverlayChanged = { perfOverlayVersion.intValue++ },
                        onExitGame = {
                            scope.launch { drawerState.close() }
                            showBackNotice.value = true
                        }
                    )
                }
            ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (perfOverlayState.value) {
                    key(perfOverlayVersion.intValue) {
                        PerformanceOverlay(mainViewModel)
                    }
                }

                mainViewModel.setProgressStates(showLoading, progressValue, progress)

                // touch surface
                Surface(color = Color.Transparent, modifier = Modifier
                    .fillMaxSize()
                    .padding(0.dp)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (showController.value)
                                    continue

                                val change = event
                                    .component1()
                                    .firstOrNull()
                                change?.apply {
                                    val position = this.position

                                    when (event.type) {
                                        PointerEventType.Press -> {
                                            KenjinxNative.inputSetTouchPoint(
                                                position.x.roundToInt(),
                                                position.y.roundToInt()
                                            )
                                        }
                                        PointerEventType.Release -> {
                                            KenjinxNative.inputReleaseTouchPoint()
                                        }
                                        PointerEventType.Move -> {
                                            KenjinxNative.inputSetTouchPoint(
                                                position.x.roundToInt(),
                                                position.y.roundToInt()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }) {
                }

                if (!showLoading.value) {
                    // Retrieve the current preset from QuickSettings (this happens again with every recomposition – so changes made after saving will also be reflected)
                    val preset = QuickSettings(mainViewModel.activity).virtualControllerPreset

                    when (preset) {
                        VirtualControllerPreset.Default -> GameControllerMelo.Compose(mainViewModel)
                        VirtualControllerPreset.Layout2  -> GameController2.Compose(mainViewModel)
                        VirtualControllerPreset.Layout3  -> GameController3.Compose(mainViewModel)
                        VirtualControllerPreset.Layout4  -> GameController4.Compose(mainViewModel)
                        VirtualControllerPreset.Layout5  -> GameController5.Compose(mainViewModel)
                        VirtualControllerPreset.Layout6  -> GameController6.Compose(mainViewModel)
                        VirtualControllerPreset.Layout7  -> GameController.Compose(mainViewModel)
                    }

                    // --- Top-right button: opens the game menu drawer
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(48.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                    ) {
                        IconButton(onClick = {
                            scope.launch { runCatching { drawerState.open() } }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = stringResource(R.string.game_menu_title)
                            )
                        }
                    }
                }

                // If the software keyboard is open, catch Back and close ONLY the dialog.
                val uiHandler = mainViewModel.activity.uiHandler
                BackHandler(enabled = uiHandler.showMessage.value) {
                    KenjinxNative.uiHandlerSetResponse(false, "")
                    uiHandler.showMessage.value = false
                }
                BackHandler(enabled = !drawerState.isOpen) {
                    showBackNotice.value = true
                }

                SimpleAlertDialog.Progress(
                    showDialog = showLoading,
                    progressText = progress.value,
                    progressValue = progressValue.floatValue
                )

                SimpleAlertDialog.Confirmation(
                    showDialog = showBackNotice,
                    title = stringResource(R.string.game_exit_game),
                    message = stringResource(R.string.game_exit_message),
                    confirmText = stringResource(R.string.game_exit_game),
                    dismissText = stringResource(R.string.common_dismiss),
                    onConfirm = {
                        mainViewModel.closeGame()
                        mainViewModel.navController?.popBackStack()
                        mainViewModel.activity.isGameRunning = false
                    }
                )

                mainViewModel.activity.uiHandler.Compose()
            }
            }
        }

        @Composable
        fun PerformanceOverlay(mainViewModel: MainViewModel) {
            val fifo = remember { mutableDoubleStateOf(0.0) }
            val gameFps = remember { mutableDoubleStateOf(0.0) }
            val gameTime = remember { mutableDoubleStateOf(0.0) }
            val usedMem = remember { mutableIntStateOf(0) }
            val totalMem = remember { mutableIntStateOf(0) }
            val appMem = remember { mutableIntStateOf(0) }
            val batteryTempC = remember { mutableFloatStateOf(0f) }
            val batteryCurrentMa = remember { mutableIntStateOf(0) }
            val batteryCapacityPct = remember { mutableIntStateOf(0) }

            val perfSettings = remember { QuickSettings(mainViewModel.activity) }
            val showBackground = perfSettings.perfOverlayBackground
            val position = perfSettings.perfOverlayPosition
            val layout = perfSettings.perfOverlayLayout
            val showFps = perfSettings.perfOverlayShowFps
            val showFrametime = perfSettings.perfOverlayShowFrametime
            val showAppMemory = perfSettings.perfOverlayShowAppMemory
            val showSystemMemory = perfSettings.perfOverlayShowSystemMemory
            val showBatteryTemp = perfSettings.perfOverlayShowBatteryTemp
            val tempUnit = perfSettings.perfOverlayBatteryTempUnit
            val showBatteryInfo = perfSettings.perfOverlayShowBatteryInfo

            DisposableEffect(Unit) {
                onDispose { mainViewModel.perfOverlayActive = false }
            }

            val alignment = when (position) {
                QuickSettings.PerfOverlayPosition.TopLeft -> Alignment.TopStart
                QuickSettings.PerfOverlayPosition.TopCenter -> Alignment.TopCenter
                QuickSettings.PerfOverlayPosition.TopRight -> Alignment.TopEnd
                QuickSettings.PerfOverlayPosition.BottomLeft -> Alignment.BottomStart
                QuickSettings.PerfOverlayPosition.BottomCenter -> Alignment.BottomCenter
                QuickSettings.PerfOverlayPosition.BottomRight -> Alignment.BottomEnd
            }

            val fps = gameFps.doubleValue
            val fpsColor = when {
                fps >= 50.0 -> Color(0xFF4CAF50)
                fps >= 30.0 -> Color(0xFFFFC107)
                else -> Color(0xFFF44336)
            }

            @Composable
            fun StatRow(label: String, value: String) {
                Row(
                    modifier = Modifier.width(208.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        text = value,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            @Composable
            fun HudChip(label: String, value: String) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = label,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        text = value,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            @Composable
            fun HudDivider() {
                VerticalDivider(
                    modifier = Modifier.height(28.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }

            var gameTimeVal = 0.0
            if (!gameTime.doubleValue.isInfinite()) {
                gameTimeVal = gameTime.doubleValue
            }
            val tempDisplay = if (tempUnit == QuickSettings.BatteryTempUnit.Fahrenheit) {
                "${String.format(Locale.getDefault(), "%.1f", batteryTempC.floatValue * 9f / 5f + 32f)} °F"
            } else {
                "${String.format(Locale.getDefault(), "%.1f", batteryTempC.floatValue)} °C"
            }
            val currentMa = kotlin.math.abs(batteryCurrentMa.intValue)

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = alignment
            ) {
                Surface(
                    modifier = Modifier.padding(8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (showBackground) MaterialTheme.colorScheme.surface.copy(alpha = 0.85f) else Color.Transparent,
                    border = if (showBackground) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)) else null
                ) {
                    if (layout == QuickSettings.PerfOverlayLayout.Horizontal) {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (showFps) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = String.format(Locale.getDefault(), "%.1f", fps),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = fpsColor
                                    )
                                    Text(
                                        text = " FPS",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                }
                            }
                            if (showFrametime) {
                                if (showFps) HudDivider()
                                HudChip(
                                    label = stringResource(R.string.perf_overlay_frametime),
                                    value = "${String.format(Locale.getDefault(), "%.1f", gameTimeVal)} ms"
                                )
                                HudChip(
                                    label = stringResource(R.string.perf_overlay_speed),
                                    value = "${String.format(Locale.getDefault(), "%.1f", fifo.doubleValue)} %"
                                )
                            }
                            if (showAppMemory) {
                                if (showFps || showFrametime) HudDivider()
                                HudChip(
                                    label = stringResource(R.string.perf_overlay_app_memory),
                                    value = "${appMem.intValue} MB"
                                )
                            }
                            if (showSystemMemory) {
                                if (showFps || showFrametime || showAppMemory) HudDivider()
                                HudChip(
                                    label = stringResource(R.string.perf_overlay_system_memory),
                                    value = "${usedMem.intValue} / ${totalMem.intValue} MB"
                                )
                            }
                            if (showBatteryTemp && batteryTempC.floatValue > 0f) {
                                if (showFps || showFrametime || showAppMemory || showSystemMemory) HudDivider()
                                HudChip(
                                    label = stringResource(R.string.perf_overlay_battery_temp),
                                    value = tempDisplay
                                )
                            }
                            if (showBatteryInfo && batteryCapacityPct.intValue > 0) {
                                if (showFps || showFrametime || showAppMemory || showSystemMemory || (showBatteryTemp && batteryTempC.floatValue > 0f)) HudDivider()
                                HudChip(
                                    label = stringResource(R.string.perf_overlay_battery_info),
                                    value = "$currentMa mA · ${batteryCapacityPct.intValue}%"
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (showFps) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = String.format(Locale.getDefault(), "%.1f", fps),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = fpsColor
                                    )
                                    Text(
                                        text = " FPS",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                }
                            }
                            if (showFrametime) {
                                StatRow(
                                    label = stringResource(R.string.perf_overlay_frametime),
                                    value = "${String.format(Locale.getDefault(), "%.1f", gameTimeVal)} ms"
                                )
                                StatRow(
                                    label = stringResource(R.string.perf_overlay_speed),
                                    value = "${String.format(Locale.getDefault(), "%.1f", fifo.doubleValue)} %"
                                )
                            }
                            if (showAppMemory) {
                                StatRow(
                                    label = stringResource(R.string.perf_overlay_app_memory),
                                    value = "${appMem.intValue} MB"
                                )
                            }
                            if (showSystemMemory) {
                                StatRow(
                                    label = stringResource(R.string.perf_overlay_system_memory),
                                    value = "${usedMem.intValue} / ${totalMem.intValue} MB"
                                )
                            }
                            if (showBatteryTemp && batteryTempC.floatValue > 0f) {
                                StatRow(
                                    label = stringResource(R.string.perf_overlay_battery_temp),
                                    value = tempDisplay
                                )
                            }
                            if (showBatteryInfo && batteryCapacityPct.intValue > 0) {
                                StatRow(
                                    label = stringResource(R.string.perf_overlay_battery_info),
                                    value = "$currentMa mA · ${batteryCapacityPct.intValue}%"
                                )
                            }
                        }
                    }
                }
            }

            mainViewModel.setStatStates(fifo, gameFps, gameTime, usedMem, totalMem, appMem, batteryTempC, batteryCurrentMa, batteryCapacityPct)
        }
    }
}
