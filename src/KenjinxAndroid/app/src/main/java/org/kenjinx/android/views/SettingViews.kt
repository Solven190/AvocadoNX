package org.kenjinx.android.views

import org.kenjinx.android.R

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VideogameAsset
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Label
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.documentfile.provider.DocumentFile
import com.anggrayudi.storage.file.extension
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.snapshotFlow
import kotlinx.coroutines.launch
import kotlin.concurrent.thread
import kotlin.math.roundToInt
import org.kenjinx.android.AppLocale
import org.kenjinx.android.MainActivity
import org.kenjinx.android.providers.DocumentProvider
import org.kenjinx.android.ui.theme.AppThemeEnum
import org.kenjinx.android.ui.theme.ThemeMode
import org.kenjinx.android.ui.theme.getSavedTheme
import org.kenjinx.android.ui.theme.getSavedThemeMode
import org.kenjinx.android.ui.theme.saveThemeMode
import org.kenjinx.android.ui.theme.saveThemePreference
import org.kenjinx.android.ui.theme.glassPanel
import org.kenjinx.android.viewmodels.DataImportState
import org.kenjinx.android.viewmodels.DataResetState
import org.kenjinx.android.viewmodels.FirmwareInstallState
import org.kenjinx.android.viewmodels.KeyInstallState
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.viewmodels.SettingsViewModel
import org.kenjinx.android.viewmodels.MemoryConfiguration
import org.kenjinx.android.viewmodels.MemoryManagerMode
import org.kenjinx.android.viewmodels.VSyncMode
import org.kenjinx.android.widgets.SimpleAlertDialog

// >>> QuickSettings + OrientationPreference
import org.kenjinx.android.viewmodels.QuickSettings
import org.kenjinx.android.viewmodels.QuickSettings.OrientationPreference
import org.kenjinx.android.viewmodels.QuickSettings.OverlayMenuPosition // ← NEU

// Import enums
import org.kenjinx.android.SystemLanguage
import org.kenjinx.android.RegionCode

import org.kenjinx.android.viewmodels.QuickSettings.VirtualControllerPreset

// >>> KenjinxNative for live switching of the threading backend
import org.kenjinx.android.KenjinxNative
import androidx.compose.ui.res.stringResource

class SettingViews {
    companion object {
        const val EXPANSTION_TRANSITION_DURATION = 450
        const val IMPORT_CODE = 12341

        @OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
        @Composable
        fun Main(settingsViewModel: SettingsViewModel, mainViewModel: MainViewModel) {
            var selectedCategoryIndex by remember { mutableIntStateOf(0) }
            var isSearchActive by remember { mutableStateOf(false) }
            var searchQuery by remember { mutableStateOf("") }
            val searchMatchCount = remember { mutableIntStateOf(0) }
            
            val loaded = remember { mutableStateOf(false) }
            val memoryManagerMode = remember { mutableStateOf(MemoryManagerMode.HostMappedUnsafe) }
            val useNce = remember { mutableStateOf(false)  }
            val memoryConfiguration = remember { mutableStateOf(MemoryConfiguration.MemoryConfiguration4GiB)  }
            val vSyncMode = remember { mutableStateOf(VSyncMode.Switch) }
            val enableDocked = remember { mutableStateOf(false) }
            val enablePptc = remember { mutableStateOf(false) }
            val enableLowPowerPptc = remember { mutableStateOf(false) }
            val enableJitCacheEviction = remember { mutableStateOf(false) }
            val enableFsIntegrityChecks = remember { mutableStateOf(false) }
            val fsGlobalAccessLogMode = remember { mutableIntStateOf(0) }
            val ignoreMissingServices = remember { mutableStateOf(false) }
            val enableShaderCache = remember { mutableStateOf(false) }
            val enableTextureRecompression = remember { mutableStateOf(false) }
            val enableMacroHLE = remember { mutableStateOf(false) }
            val stretchToFullscreen = remember { mutableStateOf(false) }
            val resScale = remember { mutableFloatStateOf(1f) }
            val maxAnisotropy = remember { mutableFloatStateOf(0f) }
            val useVirtualController = remember { mutableStateOf(true) }
            val showKeyDialog = remember { mutableStateOf(false) }
            val keyInstallState = remember { mutableStateOf(KeyInstallState.File) }
            val showFirwmareDialog = remember { mutableStateOf(false) }
            val firmwareInstallState = remember { mutableStateOf(FirmwareInstallState.File) }
            val firmwareVersion = remember { mutableStateOf(mainViewModel.firmwareVersion) }
            val showDataResetDialog = remember { mutableStateOf(false) }
            val showDataImportDialog = remember { mutableStateOf(false) }
            val dataResetState = remember { mutableStateOf(DataResetState.Query) }
            val dataImportState = remember { mutableStateOf(DataImportState.File) }
            val dataFile = remember { mutableStateOf<DocumentFile?>(null) }
            val isGrid = remember { mutableStateOf(true) }
            val useSwitchLayout = remember { mutableStateOf(true) }
            val enableMotion = remember { mutableStateOf(true) }
            val vcPreset = remember {
                mutableStateOf(QuickSettings(mainViewModel.activity).virtualControllerPreset)
            }
            val enablePerformanceMode = remember { mutableStateOf(true) }
            val controllerStickSensitivity = remember { mutableFloatStateOf(1.0f) }

            // --- Controller Scale (0.5 .. 1.5), loaded directly from QuickSettings
            val controllerScale = remember {
                mutableFloatStateOf(QuickSettings(mainViewModel.activity).controllerScale)
            }

            val enableStubLogs = remember { mutableStateOf(true) }
            val enableInfoLogs = remember { mutableStateOf(true) }
            val enableWarningLogs = remember { mutableStateOf(true) }
            val enableErrorLogs = remember { mutableStateOf(true) }
            val enableGuestLogs = remember { mutableStateOf(true) }
            val enableFsAccessLogs = remember { mutableStateOf(true) }
            val enableTraceLogs = remember { mutableStateOf(true) }
            val enableDebugLogs = remember { mutableStateOf(true) }
            val enableGraphicsLogs = remember { mutableStateOf(true) }
            val isNavigating = remember { mutableStateOf(false) }

            // Load orientation from QuickSettings
            val orientationPref = remember {
                mutableStateOf(QuickSettings(mainViewModel.activity).orientationPreference)
            }

            // Language & Region States
            val systemLanguage = remember { mutableStateOf(SystemLanguage.AmericanEnglish) }
            val regionCode = remember { mutableStateOf(RegionCode.USA) }

            // Load overlay settings from QuickSettings
            val overlayMenuPosition = remember {
                mutableStateOf(QuickSettings(mainViewModel.activity).overlayMenuPosition)
            }
            val overlayOpacity = remember {
                mutableFloatStateOf(QuickSettings(mainViewModel.activity).overlayMenuOpacity.coerceIn(0f, 1f))
            }

            // --- Disable Threaded Rendering (Load from QuickSettings)
            val disableThreadedRendering = remember {
                mutableStateOf(QuickSettings(mainViewModel.activity).disableThreadedRendering)
            }
            val threadToggleInitialized = remember { mutableStateOf(false) }

            if (!loaded.value) {
                settingsViewModel.initializeState(
                    memoryManagerMode,
                    useNce,
                    memoryConfiguration,
                    vSyncMode,
                    enableDocked,
                    enablePptc,
                    enableLowPowerPptc,
                    enableJitCacheEviction,
                    enableFsIntegrityChecks,
                    fsGlobalAccessLogMode,
                    ignoreMissingServices,
                    enableShaderCache,
                    enableTextureRecompression,
                    enableMacroHLE,
                    stretchToFullscreen,
                    resScale,
                    maxAnisotropy,
                    useVirtualController,
                    isGrid,
                    useSwitchLayout,
                    enableMotion,
                    enablePerformanceMode,
                    controllerStickSensitivity,
                    enableStubLogs,
                    enableInfoLogs,
                    enableWarningLogs,
                    enableErrorLogs,
                    enableGuestLogs,
                    enableFsAccessLogs,
                    enableTraceLogs,
                    enableDebugLogs,
                    enableGraphicsLogs,
                    systemLanguage,
                    regionCode
                )
                loaded.value = true
            }

            // Persist every settings change as it happens, so the settings
            // screen and the rest of the app always read the same values.
            // The back-press save stays as a final flush.
            LaunchedEffect(loaded.value) {
                if (!loaded.value) return@LaunchedEffect
                snapshotFlow {
                    listOf(
                        memoryManagerMode.value,
                        useNce.value,
                        memoryConfiguration.value,
                        vSyncMode.value,
                        enableDocked.value,
                        enablePptc.value,
                        enableLowPowerPptc.value,
                        enableJitCacheEviction.value,
                        enableFsIntegrityChecks.value,
                        fsGlobalAccessLogMode.value,
                        ignoreMissingServices.value,
                        enableShaderCache.value,
                        enableTextureRecompression.value,
                        enableMacroHLE.value,
                        stretchToFullscreen.value,
                        resScale.value,
                        maxAnisotropy.value,
                        useVirtualController.value,
                        isGrid.value,
                        useSwitchLayout.value,
                        enableMotion.value,
                        enablePerformanceMode.value,
                        controllerStickSensitivity.value,
                        enableStubLogs.value,
                        enableInfoLogs.value,
                        enableWarningLogs.value,
                        enableErrorLogs.value,
                        enableGuestLogs.value,
                        enableFsAccessLogs.value,
                        enableTraceLogs.value,
                        enableDebugLogs.value,
                        enableGraphicsLogs.value,
                        systemLanguage.value,
                        regionCode.value,
                    )
                }.collect {
                    settingsViewModel.persistSettings(
                        memoryManagerMode,
                        useNce,
                        memoryConfiguration,
                        vSyncMode,
                        enableDocked,
                        enablePptc,
                        enableLowPowerPptc,
                        enableJitCacheEviction,
                        enableFsIntegrityChecks,
                        fsGlobalAccessLogMode,
                        ignoreMissingServices,
                        enableShaderCache,
                        enableTextureRecompression,
                        enableMacroHLE,
                        stretchToFullscreen,
                        resScale,
                        maxAnisotropy,
                        useVirtualController,
                        isGrid,
                        useSwitchLayout,
                        enableMotion,
                        enablePerformanceMode,
                        controllerStickSensitivity,
                        enableStubLogs,
                        enableInfoLogs,
                        enableWarningLogs,
                        enableErrorLogs,
                        enableGuestLogs,
                        enableFsAccessLogs,
                        enableTraceLogs,
                        enableDebugLogs,
                        enableGraphicsLogs,
                        systemLanguage,
                        regionCode
                    )
                }
            }

            val saveSettingsAndNavigateBack = {
                settingsViewModel.save(
                    memoryManagerMode,
                    useNce,
                    memoryConfiguration,
                    vSyncMode,
                    enableDocked,
                    enablePptc,
                    enableLowPowerPptc,
                    enableJitCacheEviction,
                    enableFsIntegrityChecks,
                    fsGlobalAccessLogMode,
                    ignoreMissingServices,
                    enableShaderCache,
                    enableTextureRecompression,
                    enableMacroHLE,
                    stretchToFullscreen,
                    resScale,
                    maxAnisotropy,
                    useVirtualController,
                    isGrid,
                    useSwitchLayout,
                    enableMotion,
                    enablePerformanceMode,
                    controllerStickSensitivity,
                    enableStubLogs,
                    enableInfoLogs,
                    enableWarningLogs,
                    enableErrorLogs,
                    enableGuestLogs,
                    enableFsAccessLogs,
                    enableTraceLogs,
                    enableDebugLogs,
                    enableGraphicsLogs,
                    systemLanguage,
                    regionCode
                )

                // Controller Scale wird separat direkt in QuickSettings gespeichert.
                if (!isNavigating.value) {
                    isNavigating.value = true
                    mainViewModel.navController?.popBackStack()

                    CoroutineScope(Dispatchers.Main).launch {
                        delay(500)
                        isNavigating.value = false
                    }
                }
            }

            BackHandler {
                saveSettingsAndNavigateBack()
            }

            val categories = listOf(
                Triple(stringResource(R.string.settings_tab_system), Icons.Outlined.Settings, 0),
                Triple(stringResource(R.string.section_graphics), Icons.Outlined.ColorLens, 1),
                Triple("CPU", Icons.Outlined.Speed, 2),
                Triple(stringResource(R.string.settings_tab_input), Icons.Outlined.VideogameAsset, 3),
                Triple(stringResource(R.string.settings_tab_interface), Icons.Outlined.Dashboard, 4),
                Triple(stringResource(R.string.settings_tab_system_files), Icons.Outlined.Folder, 5),
                Triple(stringResource(R.string.settings_tab_logging), Icons.Outlined.FileOpen, 6)
            )

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                topBar = {
                    if (isSearchActive) {
                        TopAppBar(
                            title = {
                                TextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = { isSearchActive = false; searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_close_search))
                                }
                            }
                        )
                    } else {
                        TopAppBar(title = {
                            Text(text = stringResource(R.string.settings_title))
                        },
                            navigationIcon = {
                                IconButton(onClick = saveSettingsAndNavigateBack) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                                }
                            },
                            actions = {
                                IconButton(onClick = { isSearchActive = true }) {
                                    Icon(Icons.Default.Search, contentDescription = stringResource(R.string.home_search_desc))
                                }
                            })
                    }
                }) { contentPadding ->
                Column(
                    modifier = Modifier
                        .padding(contentPadding)
                        .fillMaxSize()
                ) {
                    
                    if (searchQuery.isEmpty()) {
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
                    }

                    CompositionLocalProvider(LocalSearchTotalMatches provides searchMatchCount) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // While searching, show every tab so matches in other
                        // tabs are visible; otherwise show the selected tab.
                        val visibleTabs = if (searchQuery.isNotEmpty()) (0..6).toList() else listOf(selectedCategoryIndex)
                        visibleTabs.forEach { tabIndex ->
                        when (tabIndex) {
                            0 -> SystemTab(
                                systemLanguage, regionCode, vSyncMode, memoryConfiguration,
                                enableFsIntegrityChecks, ignoreMissingServices, enablePerformanceMode,
                                searchQuery
                            )
                            1 -> GraphicsTab(
                                enableShaderCache, enableTextureRecompression, enableMacroHLE,
                                disableThreadedRendering, stretchToFullscreen, resScale,
                                maxAnisotropy, settingsViewModel, mainViewModel, threadToggleInitialized,
                                searchQuery
                            )
                            2 -> CpuTab(
                                useNce, enablePptc, enableLowPowerPptc,
                                enableJitCacheEviction, memoryManagerMode, searchQuery
                            )
                            3 -> InputTab(
                                useVirtualController, useSwitchLayout, vcPreset,
                                controllerScale, controllerStickSensitivity, enableDocked,
                                enableMotion, mainViewModel, searchQuery
                            )
                            4 -> UserInterfaceTab(
                                orientationPref, overlayMenuPosition, overlayOpacity,
                                isGrid, mainViewModel, searchQuery
                            )
                            5 -> SystemFilesTab(
                                showKeyDialog, showFirwmareDialog, firmwareVersion,
                                showDataResetDialog, showDataImportDialog, settingsViewModel, mainViewModel,
                                searchQuery
                            )
                            6 -> LoggingTab(
                                enableStubLogs, enableInfoLogs, enableWarningLogs, enableErrorLogs,
                                enableGuestLogs, enableTraceLogs, enableFsAccessLogs, enableDebugLogs,
                                enableGraphicsLogs, fsGlobalAccessLogMode, mainViewModel, searchQuery
                            )
                        }
                        }

                        if (searchQuery.isNotEmpty() && searchMatchCount.intValue == 0) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SearchOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(56.dp),
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = stringResource(R.string.settings_search_no_results),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_search_no_results_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                    }
                }

                // --- Dialogs ---

                SimpleAlertDialog.Custom(
                    showDialog = showKeyDialog,
                    onDismissRequest = {
                        if (keyInstallState.value != KeyInstallState.Install) {
                            showKeyDialog.value = false
                            settingsViewModel.clearKeySelection(keyInstallState)
                            keyInstallState.value = KeyInstallState.File
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_key_installation_title),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            textAlign = TextAlign.Center
                        )

                        when (keyInstallState.value) {
                            KeyInstallState.File -> {
                                Text(
                                    text = stringResource(R.string.dialog_key_install_select_file),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            settingsViewModel.selectKey(
                                                keyInstallState
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_select_file))
                                    }
                                    Button(
                                        onClick = {
                                            showKeyDialog.value = false
                                            settingsViewModel.clearKeySelection(keyInstallState)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.common_cancel))
                                    }
                                }
                            }
                            KeyInstallState.Query -> {
                                Text(
                                    text = stringResource(R.string.dialog_key_install_confirm),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            settingsViewModel.installKey(
                                                keyInstallState
                                            )

                                            if (keyInstallState.value == KeyInstallState.File) {
                                                showKeyDialog.value = false
                                                settingsViewModel.clearKeySelection(keyInstallState)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_yes))
                                    }
                                    Button(
                                        onClick = {
                                            showKeyDialog.value = false
                                            settingsViewModel.clearKeySelection(keyInstallState)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_no))
                                    }
                                }
                            }
                            KeyInstallState.Install -> {
                                Text(
                                    text = stringResource(R.string.dialog_key_installing),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                )
                            }
                            KeyInstallState.Done -> {
                                Text(
                                    text = stringResource(R.string.dialog_key_installed),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            showKeyDialog.value = false
                                            settingsViewModel.clearKeySelection(keyInstallState)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.common_close))
                                    }
                                }
                            }
                            KeyInstallState.Cancelled -> {
                                val file = settingsViewModel.selectedKeyFile
                                if (file != null) {
                                    if (file.extension == "key") {
                                        Text(
                                            text = stringResource(R.string.error_unknown_check_logs),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 8.dp, bottom = 8.dp),
                                            textAlign = TextAlign.Start
                                        )
                                    } else {
                                        Text(
                                            text = stringResource(R.string.error_file_type_not_supported),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 8.dp, bottom = 8.dp),
                                            textAlign = TextAlign.Start
                                        )
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.error_file_type_not_supported),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 8.dp, bottom = 8.dp),
                                        textAlign = TextAlign.Start
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Button(
                                        onClick = {
                                            showKeyDialog.value = false
                                            settingsViewModel.clearKeySelection(keyInstallState)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.common_close))
                                    }
                                }
                            }
                        }
                    }
                }
                SimpleAlertDialog.Custom(
                    showDialog = showFirwmareDialog,
                    onDismissRequest = {
                        if (firmwareInstallState.value != FirmwareInstallState.Install) {
                            showFirwmareDialog.value = false
                            settingsViewModel.clearFirmwareSelection(firmwareInstallState)
                            firmwareInstallState.value = FirmwareInstallState.File
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_firmware_installation_title),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            textAlign = TextAlign.Center
                        )

                        when (firmwareInstallState.value) {
                            FirmwareInstallState.File -> {
                                Text(
                                    text = stringResource(R.string.dialog_firmware_install_select_file),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            settingsViewModel.selectFirmware(firmwareInstallState)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_select_file))
                                    }
                                    Button(
                                        onClick = {
                                            showFirwmareDialog.value = false
                                            settingsViewModel.clearFirmwareSelection(firmwareInstallState)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.common_cancel))
                                    }
                                }
                            }
                            FirmwareInstallState.Query -> {
                                Text(
                                    text = stringResource(R.string.dialog_firmware_install_confirm, settingsViewModel.selectedFirmwareVersion),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            settingsViewModel.installFirmware(firmwareInstallState)

                                            if (firmwareInstallState.value == FirmwareInstallState.File) {
                                                showFirwmareDialog.value = false
                                                settingsViewModel.clearFirmwareSelection(firmwareInstallState)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_yes))
                                    }
                                    Button(
                                        onClick = {
                                            showFirwmareDialog.value = false
                                            settingsViewModel.clearFirmwareSelection(firmwareInstallState)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_no))
                                    }
                                }
                            }
                            FirmwareInstallState.Verifying -> {
                                Text(
                                    text = stringResource(R.string.dialog_firmware_verifying),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                )
                            }
                            FirmwareInstallState.Install -> {
                                Text(
                                    text = stringResource(R.string.installing_firmware, settingsViewModel.selectedFirmwareVersion),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                )
                            }
                            FirmwareInstallState.Done -> {
                                Text(
                                    text = stringResource(R.string.dialog_firmware_installed, settingsViewModel.selectedFirmwareVersion),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                firmwareVersion.value = mainViewModel.firmwareVersion

                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            showFirwmareDialog.value = false
                                            settingsViewModel.clearFirmwareSelection(firmwareInstallState)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.common_close))
                                    }
                                }
                            }
                            FirmwareInstallState.Cancelled -> {
                                val file = settingsViewModel.selectedFirmwareFile
                                if (file != null) {
                                    if (file.extension == "xci" || file.extension == "zip") {
                                        if (settingsViewModel.selectedFirmwareVersion.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.error_firmware_version_not_found),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 8.dp, bottom = 8.dp),
                                                textAlign = TextAlign.Start
                                            )
                                        } else {
                                            Text(
                                                text = stringResource(R.string.error_unknown_check_logs),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 8.dp, bottom = 8.dp),
                                                textAlign = TextAlign.Start
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = stringResource(R.string.error_file_type_not_supported),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 8.dp, bottom = 8.dp),
                                            textAlign = TextAlign.Start
                                        )
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.error_file_type_not_supported),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 8.dp, bottom = 8.dp),
                                        textAlign = TextAlign.Start
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Button(
                                        onClick = {
                                            showFirwmareDialog.value = false
                                            settingsViewModel.clearFirmwareSelection(firmwareInstallState)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.common_close))
                                    }
                                }
                            }
                        }
                    }
                }
                SimpleAlertDialog.Custom(
                    showDialog = showDataResetDialog,
                    onDismissRequest = {
                        if (dataResetState.value != DataResetState.Reset) {
                            showDataResetDialog.value = false
                            dataResetState.value = DataResetState.Query
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_app_data_reinit_title),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            textAlign = TextAlign.Center
                        )

                        when (dataResetState.value) {
                            DataResetState.Query -> {
                                Text(
                                    text = stringResource(R.string.dialog_app_data_reinit_confirm),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            thread {
                                                settingsViewModel.resetAppData(dataResetState)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_yes))
                                    }
                                    Button(
                                        onClick = {
                                            showDataResetDialog.value = false
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_no))
                                    }
                                }
                            }
                            DataResetState.Reset -> {
                                Text(
                                    text = stringResource(R.string.dialog_app_data_resetting),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                )
                            }
                            DataResetState.Done -> {
                                Text(
                                    text = stringResource(R.string.dialog_app_data_reset_done),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )

                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            showDataResetDialog.value = false
                                            firmwareVersion.value = mainViewModel.firmwareVersion
                                            dataResetState.value = DataResetState.Query
                                            mainViewModel.userViewModel.refreshUsers()
                                            mainViewModel.homeViewModel.requestReload()
                                            mainViewModel.activity.shutdownAndRestart()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.common_close))
                                    }
                                }
                            }
                        }
                    }
                }
                SimpleAlertDialog.Custom(
                    showDialog = showDataImportDialog,
                    onDismissRequest = {
                        if (dataImportState.value != DataImportState.Import) {
                            showDataImportDialog.value = false
                            dataFile.value = null
                            dataImportState.value = DataImportState.File
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.dialog_app_data_import_title),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            textAlign = TextAlign.Center
                        )

                        when (dataImportState.value) {
                            DataImportState.File -> {
                                Text(
                                    text = stringResource(R.string.dialog_app_data_import_select_file),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val storage = MainActivity.StorageHelper
                                            storage?.apply {
                                                val callBack = this.onFileSelected
                                                onFileSelected = { requestCode, files ->
                                                    run {
                                                        onFileSelected = callBack
                                                        if (requestCode == IMPORT_CODE) {
                                                            val file = files.firstOrNull()
                                                            file?.apply {
                                                                if (this.extension == "zip") {
                                                                    dataFile.value = this
                                                                    dataImportState.value = DataImportState.Query
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                openFilePicker(
                                                    IMPORT_CODE,
                                                    filterMimeTypes = arrayOf("application/zip")
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_select_file))
                                    }
                                    Button(
                                        onClick = {
                                            showDataImportDialog.value = false
                                            dataFile.value = null
                                            dataImportState.value = DataImportState.File
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.common_cancel))
                                    }
                                }
                            }
                            DataImportState.Query -> {
                                Text(
                                    text = stringResource(R.string.dialog_app_data_import_confirm),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val file = dataFile.value
                                            dataFile.value = null
                                            file?.apply {
                                                thread {
                                                    settingsViewModel.importAppData(this, dataImportState)
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_yes))
                                    }
                                    Button(
                                        onClick = {
                                            showDataImportDialog.value = false
                                            dataFile.value = null
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.dialog_no))
                                    }
                                }
                            }
                            DataImportState.Import -> {
                                Text(
                                    text = stringResource(R.string.dialog_app_data_importing),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                )
                            }

                            DataImportState.Done -> {
                                Text(
                                    text = stringResource(R.string.dialog_app_data_import_done),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )

                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 16.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            showDataImportDialog.value = false
                                            dataFile.value = null
                                            firmwareVersion.value = mainViewModel.firmwareVersion
                                            dataImportState.value = DataImportState.File
                                            mainViewModel.userViewModel.refreshUsers()
                                            mainViewModel.homeViewModel.requestReload()
                                            mainViewModel.activity.shutdownAndRestart()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 8.dp)
                                    ) {
                                        Text(text = stringResource(R.string.common_close))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        @Composable
        // Counts the rows visible inside one card (for search) and across the
        // whole settings screen (for the no-results message).
        private val LocalCardMatches = staticCompositionLocalOf<MutableState<Int>?> { null }
        private val LocalSearchTotalMatches = staticCompositionLocalOf<MutableState<Int>?> { null }

        @Composable
        private fun RegisterSearchMatch() {
            val cardMatches = LocalCardMatches.current
            val totalMatches = LocalSearchTotalMatches.current
            DisposableEffect(Unit) {
                cardMatches?.let { it.value++ }
                totalMatches?.let { it.value++ }
                onDispose {
                    cardMatches?.let { it.value-- }
                    totalMatches?.let { it.value-- }
                }
            }
        }

        fun SettingsCard(title: String, searchQuery: String = "", content: @Composable ColumnScope.() -> Unit) {
            val visibleCount = remember { mutableIntStateOf(0) }
            val collapsed = searchQuery.isNotEmpty() && visibleCount.intValue == 0
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .then(
                        if (collapsed) Modifier.size(0.dp)
                        else Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    .glassPanel(shape = RoundedCornerShape(24.dp))
            ) {
                CompositionLocalProvider(LocalCardMatches provides visibleCount) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (searchQuery.isEmpty() || title.contains(searchQuery, true)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                        }
                        content()
                    }
                }
            }
        }

        @Composable
        fun SettingSwitchItem(
            title: String,
            description: String,
            isChecked: Boolean,
            onCheckedChange: (Boolean) -> Unit,
            searchQuery: String = ""
        ) {
            val matchesSearch = searchQuery.isEmpty() || title.contains(searchQuery, true) || description.contains(searchQuery, true)
            if (!matchesSearch) return
            RegisterSearchMatch()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCheckedChange(!isChecked) }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                    Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    if (description.isNotEmpty()) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                Switch(
                    checked = isChecked,
                    onCheckedChange = null
                )
            }
        }

        @Composable
        fun <T> SettingSelectionItem(
            title: String,
            description: String = "",
            selectedValue: T,
            options: List<T>,
            getDisplayText: (T) -> String,
            onOptionSelected: (T) -> Unit,
            searchQuery: String = ""
        ) {
            val matchesSearch = searchQuery.isEmpty() || title.contains(searchQuery, true) || description.contains(searchQuery, true) || options.any { getDisplayText(it).contains(searchQuery, true) }
            if (!matchesSearch) return
            RegisterSearchMatch()

            var showDialog by remember { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDialog = true }
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                if (description.isNotEmpty()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Text(
                    text = getDisplayText(selectedValue),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (showDialog) {
                Dialog(onDismissRequest = { showDialog = false }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 600.dp)
                            .glassPanel(shape = MaterialTheme.shapes.extraLarge, isPopup = true)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 24.dp)
                            )
                            Column(
                                modifier = Modifier.verticalScroll(rememberScrollState())
                            ) {
                                options.forEach { option ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onOptionSelected(option)
                                                showDialog = false
                                            }
                                            .padding(vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(
                                            selected = option == selectedValue,
                                            onClick = null,
                                            modifier = Modifier.padding(end = 16.dp)
                                        )
                                        Text(
                                            text = getDisplayText(option),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Start,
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
        fun SettingActionItem(
            title: String,
            description: String,
            searchQuery: String = "",
            actionContent: @Composable () -> Unit
        ) {
            val matchesSearch = searchQuery.isEmpty() || title.contains(searchQuery, true) || description.contains(searchQuery, true)
            if (!matchesSearch) return
            RegisterSearchMatch()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                    Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    if (description.isNotEmpty()) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                actionContent()
            }
        }

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun SettingSliderItem(
            title: String,
            description: String,
            value: Float,
            valueRange: ClosedFloatingPointRange<Float>,
            steps: Int,
            onValueChange: (Float) -> Unit,
            valueText: (Float) -> String,
            onValueChangeFinished: (() -> Unit)? = null,
            searchQuery: String = ""
        ) {
            val matchesSearch = searchQuery.isEmpty() || title.contains(searchQuery, true) || description.contains(searchQuery, true)
            if (!matchesSearch) return
            RegisterSearchMatch()

            val interactionSource = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (description.isNotEmpty()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                    )
                }
                Slider(
                    modifier = Modifier.fillMaxWidth(),
                    value = value,
                    onValueChange = onValueChange,
                    valueRange = valueRange,
                    steps = steps,
                    interactionSource = interactionSource,
                    onValueChangeFinished = onValueChangeFinished,
                    thumb = {
                        Label(
                            label = {
                                PlainTooltip(
                                    modifier = Modifier
                                        .sizeIn(45.dp, 25.dp)
                                        .wrapContentWidth()
                                ) {
                                    Text(valueText(value))
                                }
                            },
                            interactionSource = interactionSource
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(44.dp)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                            )
                        }
                    }
                )
            }
        }

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun GraphicsTab(
            enableShaderCache: MutableState<Boolean>,
            enableTextureRecompression: MutableState<Boolean>,
            enableMacroHLE: MutableState<Boolean>,
            disableThreadedRendering: MutableState<Boolean>,
            stretchToFullscreen: MutableState<Boolean>,
            resScale: MutableState<Float>,
            maxAnisotropy: MutableState<Float>,
            settingsViewModel: SettingsViewModel,
            mainViewModel: MainViewModel,
            threadToggleInitialized: MutableState<Boolean>,
            searchQuery: String
        ) {
            val scaleOptions = listOf(
                0.5f to stringResource(R.string.resolution_scale_0_5x),
                0.75f to stringResource(R.string.resolution_scale_0_75x),
                1f to stringResource(R.string.resolution_scale_1_0x),
                2f to stringResource(R.string.resolution_scale_2_0x),
                3f to stringResource(R.string.resolution_scale_3_0x),
                4f to stringResource(R.string.resolution_scale_4_0x)
            )
            
            val anisotropyOptions = listOf(
                0.0f to "0x",
                1.0f to "2x",
                2.0f to "4x",
                3.0f to "8x",
                4.0f to "16x"
            )

            SettingsCard(title = stringResource(R.string.settings_section_rendering), searchQuery = searchQuery) {
                SettingSelectionItem(
                    title = stringResource(R.string.setting_resolution),
                    description = stringResource(R.string.desc_resolution_scale),
                    selectedValue = resScale.value,
                    options = scaleOptions.map { it.first },
                    getDisplayText = { scale -> scaleOptions.find { it.first == scale }?.second ?: "${scale}x" },
                    onOptionSelected = { scale -> resScale.value = scale },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSelectionItem(
                    title = stringResource(R.string.anisotropic_filtering),
                    description = stringResource(R.string.desc_anisotropic_filtering),
                    selectedValue = maxAnisotropy.value,
                    options = anisotropyOptions.map { it.first },
                    getDisplayText = { anisotropy -> anisotropyOptions.find { it.first == anisotropy }?.second ?: "${anisotropy}x" },
                    onOptionSelected = { anisotropy -> maxAnisotropy.value = anisotropy },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.disable_threaded_rendering),
                    description = stringResource(R.string.desc_disable_threaded_rendering),
                    isChecked = disableThreadedRendering.value,
                    onCheckedChange = { disableThreadedRendering.value = it },
                    searchQuery = searchQuery
                )
            }

            SettingsCard(title = stringResource(R.string.settings_section_post_processing), searchQuery = searchQuery) {
                SettingSwitchItem(
                    title = stringResource(R.string.stretch_to_fullscreen),
                    description = stringResource(R.string.desc_stretch_to_fullscreen),
                    isChecked = stretchToFullscreen.value,
                    onCheckedChange = { stretchToFullscreen.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.shader_cache),
                    description = stringResource(R.string.desc_shader_cache),
                    isChecked = enableShaderCache.value,
                    onCheckedChange = { enableShaderCache.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.texture_recompression),
                    description = stringResource(R.string.desc_texture_recompression),
                    isChecked = enableTextureRecompression.value,
                    onCheckedChange = { enableTextureRecompression.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.macro_hle),
                    description = stringResource(R.string.desc_macro_hle),
                    isChecked = enableMacroHLE.value,
                    onCheckedChange = { enableMacroHLE.value = it },
                    searchQuery = searchQuery
                )
            }

            SettingsCard(title = stringResource(R.string.label_gpu_driver), searchQuery = searchQuery) {
                val isDriverSelectorOpen = remember { mutableStateOf(false) }
                SettingActionItem(
                    title = stringResource(R.string.action_install_custom_driver),
                    description = stringResource(R.string.desc_install_driver),
                    searchQuery = searchQuery
                ) {
                    FilledTonalIconButton(
                        onClick = { isDriverSelectorOpen.value = true }
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = stringResource(R.string.action_install))
                    }
                }

                SimpleAlertDialog.Custom(
                    showDialog = isDriverSelectorOpen,
                    onDismissRequest = { isDriverSelectorOpen.value = false },
                    properties = DialogProperties(usePlatformDefaultWidth = false),
                ) {
                    VulkanDriverViews.Main(settingsViewModel.activity, isDriverSelectorOpen)
                }
            }

            LaunchedEffect(disableThreadedRendering.value) {
                if (!threadToggleInitialized.value) {
                    threadToggleInitialized.value = true
                } else {
                    val qs = QuickSettings(mainViewModel.activity)
                    qs.disableThreadedRendering = disableThreadedRendering.value
                    qs.save()

                    val mode = if (disableThreadedRendering.value) 1 /*Single*/ else 2 /*Threaded*/

                    thread {
                        try {
                            KenjinxNative.graphicsSetPresentEnabled(false)
                            KenjinxNative.deviceWaitForGpuDone(500)
                            KenjinxNative.graphicsSetBackendThreading(mode)
                            KenjinxNative.deviceRecreateSwapchain()
                        } finally {
                            KenjinxNative.graphicsSetPresentEnabled(true)
                        }
                    }
                }
            }
        }

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        // Localized theme and mode names (the enums carry no display strings).
        @Composable
        private fun AppThemeEnum.localizedName(): String = when (this) {
            AppThemeEnum.PURPLE -> stringResource(R.string.theme_purple)
            AppThemeEnum.MARCESCENCE -> stringResource(R.string.theme_marcescence)
            AppThemeEnum.GREEN -> stringResource(R.string.theme_green)
            AppThemeEnum.RED -> stringResource(R.string.theme_red)
            AppThemeEnum.PINK -> stringResource(R.string.theme_pink)
            AppThemeEnum.MONOCHROME -> stringResource(R.string.theme_monochrome)
            AppThemeEnum.OCEAN -> stringResource(R.string.theme_ocean)
            AppThemeEnum.HALLOWEEN -> stringResource(R.string.theme_halloween)
            AppThemeEnum.SUNSET -> stringResource(R.string.theme_sunset)
            AppThemeEnum.AMBER -> stringResource(R.string.theme_amber)
            AppThemeEnum.MIDNIGHT -> stringResource(R.string.theme_midnight)
            AppThemeEnum.NORD -> stringResource(R.string.theme_nord)
            AppThemeEnum.DRACULA -> stringResource(R.string.theme_dracula)
            AppThemeEnum.CHRISTMAS -> stringResource(R.string.theme_christmas)
            AppThemeEnum.SOLARIZED -> stringResource(R.string.theme_solarized)
            AppThemeEnum.GRUVBOX -> stringResource(R.string.theme_gruvbox)
            AppThemeEnum.CATPPUCCIN -> stringResource(R.string.theme_catppuccin)
            AppThemeEnum.TOKYO_NIGHT -> stringResource(R.string.theme_tokyo_night)
            AppThemeEnum.CYBERPUNK -> stringResource(R.string.theme_cyberpunk)
            AppThemeEnum.ROSE_PINE -> stringResource(R.string.theme_rose_pine)
            AppThemeEnum.FOREST -> stringResource(R.string.theme_forest)
            AppThemeEnum.SYNTHWAVE -> stringResource(R.string.theme_synthwave)
            AppThemeEnum.CUSTOM -> stringResource(R.string.theme_custom)
        }

        @Composable
        private fun ThemeMode.localizedName(): String = when (this) {
            ThemeMode.LIGHT -> stringResource(R.string.theme_mode_light)
            ThemeMode.DARK -> stringResource(R.string.theme_mode_dark)
            ThemeMode.SYSTEM -> stringResource(R.string.theme_mode_system)
        }

        // Swatch-grid theme picker. The Custom theme has no color-picker UI,
        // so it stays hidden from the grid.
        @Composable
        private fun ThemeSwatchGrid(
            selectedTheme: AppThemeEnum,
            onThemeSelected: (AppThemeEnum) -> Unit,
            searchQuery: String,
        ) {
            val themes = remember {
                AppThemeEnum.entries.filter { it != AppThemeEnum.CUSTOM }
            }
            val title = stringResource(R.string.theme_section_title)
            val description = stringResource(R.string.desc_app_theme)
            val matchesSearch = searchQuery.isEmpty() ||
                title.contains(searchQuery, true) ||
                description.contains(searchQuery, true) ||
                themes.any { it.localizedName().contains(searchQuery, true) }
            if (!matchesSearch) return
            RegisterSearchMatch()

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                )
                if (description.isNotEmpty()) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                themes.chunked(3).forEach { rowThemes ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowThemes.forEach { theme ->
                            ThemeSwatch(
                                theme = theme,
                                name = theme.localizedName(),
                                selected = theme == selectedTheme,
                                onThemeSelected = onThemeSelected,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - rowThemes.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        @Composable
        private fun ThemeSwatch(
            theme: AppThemeEnum,
            name: String,
            selected: Boolean,
            onThemeSelected: (AppThemeEnum) -> Unit,
            modifier: Modifier = Modifier,
        ) {
            Column(
                modifier = modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onThemeSelected(theme) }
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.6f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.preset.background)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(10.dp)
                            .background(theme.preset.primary),
                    )
                    if (selected) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun UserInterfaceTab(
            orientationPref: MutableState<OrientationPreference>,
            overlayMenuPosition: MutableState<OverlayMenuPosition>,
            overlayOpacity: MutableState<Float>,
            isGrid: MutableState<Boolean>,
            mainViewModel: MainViewModel,
            searchQuery: String
        ) {
            val languageTag = remember { mutableStateOf(AppLocale.currentTag(mainViewModel.activity)) }

            SettingsCard(title = stringResource(R.string.settings_section_appearance), searchQuery = searchQuery) {
                SettingSelectionItem(
                    title = stringResource(R.string.theme_mode_title),
                    description = stringResource(R.string.desc_theme_mode),
                    selectedValue = getSavedThemeMode(mainViewModel.activity),
                    options = ThemeMode.entries.toList(),
                    getDisplayText = { it.localizedName() },
                    onOptionSelected = { mode ->
                        saveThemeMode(mainViewModel.activity, mode)
                    },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ThemeSwatchGrid(
                    selectedTheme = getSavedTheme(mainViewModel.activity),
                    onThemeSelected = { theme ->
                        saveThemePreference(mainViewModel.activity, theme)
                    },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSelectionItem(
                    title = stringResource(R.string.language_title),
                    description = stringResource(R.string.desc_language),
                    selectedValue = languageTag.value,
                    options = listOf(AppLocale.SYSTEM_DEFAULT) + AppLocale.supportedTags,
                    getDisplayText = { tag ->
                        if (tag.isEmpty()) stringResource(R.string.language_system_default)
                        else stringResource(AppLocale.nameKey(tag))
                    },
                    onOptionSelected = { tag ->
                        languageTag.value = tag
                        AppLocale.setLocale(mainViewModel.activity, tag)
                    },
                    searchQuery = searchQuery
                )
            }

            SettingsCard(title = stringResource(R.string.settings_section_display), searchQuery = searchQuery) {
                SettingSelectionItem(
                    title = stringResource(R.string.screen_orientation),
                    description = stringResource(R.string.desc_screen_orientation),
                    selectedValue = orientationPref.value,
                    options = listOf(
                        OrientationPreference.Sensor,
                        OrientationPreference.SensorLandscape,
                        OrientationPreference.SensorPortrait
                    ),
                    getDisplayText = { opt ->
                        when (opt) {
                            OrientationPreference.Sensor -> stringResource(R.string.orientation_sensor)
                            OrientationPreference.SensorLandscape -> stringResource(R.string.orientation_sensor_landscape)
                            OrientationPreference.SensorPortrait -> stringResource(R.string.orientation_sensor_portrait)
                        }
                    },
                    onOptionSelected = { sel ->
                        orientationPref.value = sel
                        val qs = QuickSettings(mainViewModel.activity)
                        qs.orientationPreference = sel
                        qs.save()

                        // 1) Set activity alignment
                        val act = mainViewModel.activity
                        act.requestedOrientation = sel.value

                        // 2) Submit rotation/size immediately to the rendering
                        val rot = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            act.display?.rotation
                        } else {
                            @Suppress("DEPRECATION")
                            act.windowManager.defaultDisplay.rotation
                        }
                        mainViewModel.gameHost?.onOrientationOrSizeChanged(rot)
                    },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSelectionItem(
                    title = stringResource(R.string.overlay_menu_position),
                    description = stringResource(R.string.desc_overlay_menu_position),
                    selectedValue = overlayMenuPosition.value,
                    options = listOf(
                        OverlayMenuPosition.BottomMiddle,
                        OverlayMenuPosition.BottomLeft,
                        OverlayMenuPosition.BottomRight,
                        OverlayMenuPosition.TopMiddle,
                        OverlayMenuPosition.TopLeft,
                        OverlayMenuPosition.TopRight
                    ),
                    getDisplayText = { opt ->
                        when (opt) {
                            OverlayMenuPosition.BottomMiddle -> stringResource(R.string.overlay_position_bottom_middle)
                            OverlayMenuPosition.BottomLeft   -> stringResource(R.string.overlay_position_bottom_left)
                            OverlayMenuPosition.BottomRight  -> stringResource(R.string.overlay_position_bottom_right)
                            OverlayMenuPosition.TopMiddle    -> stringResource(R.string.overlay_position_top_middle)
                            OverlayMenuPosition.TopLeft      -> stringResource(R.string.overlay_position_top_left)
                            OverlayMenuPosition.TopRight     -> stringResource(R.string.overlay_position_top_right)
                        }
                    },
                    onOptionSelected = { pos ->
                        overlayMenuPosition.value = pos
                        val qs = QuickSettings(mainViewModel.activity)
                        qs.overlayMenuPosition = pos
                        qs.save()
                    },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSliderItem(
                    title = stringResource(R.string.overlay_transparency),
                    description = stringResource(R.string.desc_overlay_transparency),
                    value = overlayOpacity.value,
                    valueRange = 0f..1f,
                    steps = 20,
                    onValueChange = {
                        val clamped = it.coerceIn(0f, 1f)
                        overlayOpacity.value = clamped
                        val qs = QuickSettings(mainViewModel.activity)
                        qs.overlayMenuOpacity = clamped
                        qs.save()
                    },
                    valueText = { "${(it * 100f).toInt()}%" },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.use_grid),
                    description = stringResource(R.string.desc_use_grid),
                    isChecked = isGrid.value,
                    onCheckedChange = { isGrid.value = it },
                    searchQuery = searchQuery
                )
            }
        }

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun InputTab(
            useVirtualController: MutableState<Boolean>,
            useSwitchLayout: MutableState<Boolean>,
            vcPreset: MutableState<VirtualControllerPreset>,
            controllerScale: MutableState<Float>,
            controllerStickSensitivity: MutableState<Float>,
            enableDocked: MutableState<Boolean>,
            enableMotion: MutableState<Boolean>,
            mainViewModel: MainViewModel,
            searchQuery: String
        ) {
            SettingsCard(title = stringResource(R.string.settings_section_virtual_controller), searchQuery = searchQuery) {
                SettingSwitchItem(
                    title = stringResource(R.string.use_virtual_controller),
                    description = stringResource(R.string.desc_use_virtual_controller),
                    isChecked = useVirtualController.value,
                    onCheckedChange = { useVirtualController.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.use_switch_controller_layout),
                    description = stringResource(R.string.desc_use_switch_controller_layout),
                    isChecked = useSwitchLayout.value,
                    onCheckedChange = { useSwitchLayout.value = it },
                    searchQuery = searchQuery
                )
                
                if (useVirtualController.value) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettingSelectionItem(
                        title = stringResource(R.string.controller_layout),
                        description = stringResource(R.string.desc_controller_layout),
                        selectedValue = vcPreset.value,
                        options = listOf(
                            VirtualControllerPreset.Default,
                            VirtualControllerPreset.Layout2,
                            VirtualControllerPreset.Layout3,
                            VirtualControllerPreset.Layout4,
                            VirtualControllerPreset.Layout5,
                            VirtualControllerPreset.Layout6
                        ),
                        getDisplayText = { opt ->
                            when (opt) {
                                VirtualControllerPreset.Default -> stringResource(R.string.controller_layout_default)
                                VirtualControllerPreset.Layout2 -> stringResource(R.string.controller_layout_2)
                                VirtualControllerPreset.Layout3 -> stringResource(R.string.controller_layout_3)
                                VirtualControllerPreset.Layout4 -> stringResource(R.string.controller_layout_4)
                                VirtualControllerPreset.Layout5 -> stringResource(R.string.controller_layout_5)
                                VirtualControllerPreset.Layout6 -> stringResource(R.string.controller_layout_6)
                            }
                        },
                        onOptionSelected = { preset ->
                            vcPreset.value = preset
                            val qs = QuickSettings(mainViewModel.activity)
                            qs.virtualControllerPreset = preset
                            qs.save() // sofort persistieren
                        },
                        searchQuery = searchQuery
                    )

                    // --- Controller Scale Slider (0.5x .. 1.5x) ---
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettingSliderItem(
                        title = stringResource(R.string.settings_controller_scale_title),
                        description = stringResource(R.string.desc_controller_scale),
                        value = controllerScale.value,
                        valueRange = 0.5f..1.5f,
                        steps = 19,
                        onValueChange = { v ->
                            val clamped = v.coerceIn(0.5f, 1.5f)
                            controllerScale.value = clamped
                            // Apply live to the active virtual controller (via reflection)
                            mainViewModel.controller?.let { c ->
                                try {
                                    val m = c::class.java.getMethod("setScale", Float::class.javaPrimitiveType)
                                    m.invoke(c, clamped)
                                } catch (_: Throwable) { /* Ignore if layout is without setScale */ }
                            }
                        },
                        valueText = { "${(it * 100f).roundToInt()}%" },
                        onValueChangeFinished = {
                            // Persist
                            val qs = QuickSettings(mainViewModel.activity)
                            qs.controllerScale = controllerScale.value.coerceIn(0.5f, 1.5f)
                            qs.save()
                        },
                        searchQuery = searchQuery
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SettingSliderItem(
                        title = stringResource(R.string.setting_stick_sensitivity),
                        description = stringResource(R.string.desc_controller_stick_sensitivity),
                        value = controllerStickSensitivity.value,
                        valueRange = 0.1f..2f,
                        steps = 20,
                        onValueChange = { controllerStickSensitivity.value = it },
                        valueText = { "%.2f".format(it) },
                        searchQuery = searchQuery
                    )
                }
            }

            SettingsCard(title = stringResource(R.string.settings_section_hardware_input), searchQuery = searchQuery) {
                SettingSwitchItem(
                    title = stringResource(R.string.docked_mode),
                    description = stringResource(R.string.desc_docked_mode),
                    isChecked = enableDocked.value,
                    onCheckedChange = { enableDocked.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.motion_sensor),
                    description = stringResource(R.string.desc_motion_sensor),
                    isChecked = enableMotion.value,
                    onCheckedChange = { enableMotion.value = it },
                    searchQuery = searchQuery
                )
            }
        }

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun SystemTab(
            systemLanguage: MutableState<SystemLanguage>,
            regionCode: MutableState<RegionCode>,
            vSyncMode: MutableState<VSyncMode>,
            memoryConfiguration: MutableState<MemoryConfiguration>,
            enableFsIntegrityChecks: MutableState<Boolean>,
            ignoreMissingServices: MutableState<Boolean>,
            enablePerformanceMode: MutableState<Boolean>,
            searchQuery: String
        ) {
            SettingsCard(title = stringResource(R.string.settings_section_region_language), searchQuery = searchQuery) {
                val languages = SystemLanguage.entries.toTypedArray()
                SettingSelectionItem(
                    title = stringResource(R.string.system_language),
                    description = stringResource(R.string.desc_system_language),
                    selectedValue = systemLanguage.value,
                    options = languages.toList(),
                    getDisplayText = { lang ->
                        when (lang) {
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
                    },
                    onOptionSelected = { lang -> systemLanguage.value = lang },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                val regions = RegionCode.entries.toTypedArray()
                SettingSelectionItem(
                    title = stringResource(R.string.region),
                    description = stringResource(R.string.desc_region),
                    selectedValue = regionCode.value,
                    options = regions.toList(),
                    getDisplayText = { region ->
                        when (region) {
                            RegionCode.Japan -> stringResource(R.string.region_japan)
                            RegionCode.USA -> "USA"
                            RegionCode.Europe -> stringResource(R.string.region_europe)
                            RegionCode.Australia -> stringResource(R.string.region_australia)
                            RegionCode.China -> stringResource(R.string.region_china)
                            RegionCode.Korea -> stringResource(R.string.region_korea)
                            RegionCode.Taiwan -> stringResource(R.string.region_taiwan)
                        }
                    },
                    onOptionSelected = { reg -> regionCode.value = reg },
                    searchQuery = searchQuery
                )
            }

            SettingsCard(title = stringResource(R.string.settings_section_system_behaviour), searchQuery = searchQuery) {
                val vSyncModes = VSyncMode.entries.toTypedArray()
                SettingSelectionItem(
                    title = stringResource(R.string.vsync),
                    description = stringResource(R.string.desc_vsync),
                    selectedValue = vSyncMode.value,
                    options = vSyncModes.toList(),
                    getDisplayText = { mode ->
                        when(mode) {
                            VSyncMode.Switch -> stringResource(R.string.vsync_switch)
                            VSyncMode.Unbounded -> stringResource(R.string.vsync_unbounded)
                        }
                    },
                    onOptionSelected = { mode -> vSyncMode.value = mode },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                val memoryModes = MemoryConfiguration.entries.toTypedArray()
                SettingSelectionItem(
                    title = stringResource(R.string.dram_size),
                    description = stringResource(R.string.desc_dram_size),
                    selectedValue = memoryConfiguration.value,
                    options = memoryModes.toList(),
                    getDisplayText = { configuration ->
                        when(configuration) {
                            MemoryConfiguration.MemoryConfiguration4GiB -> stringResource(R.string.dram_size_4gib)
                            MemoryConfiguration.MemoryConfiguration6GiB -> stringResource(R.string.dram_size_6gib)
                            MemoryConfiguration.MemoryConfiguration8GiB -> stringResource(R.string.dram_size_8gib)
                            MemoryConfiguration.MemoryConfiguration10GiB -> stringResource(R.string.dram_size_10gib)
                            MemoryConfiguration.MemoryConfiguration12GiB -> stringResource(R.string.dram_size_12gib)
                        }
                    },
                    onOptionSelected = { configuration -> memoryConfiguration.value = configuration },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.fs_integrity_check),
                    description = stringResource(R.string.desc_fs_integrity_check),
                    isChecked = enableFsIntegrityChecks.value,
                    onCheckedChange = { enableFsIntegrityChecks.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.ignore_missing_services),
                    description = stringResource(R.string.desc_ignore_missing_services),
                    isChecked = ignoreMissingServices.value,
                    onCheckedChange = { ignoreMissingServices.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.performance_mode),
                    description = stringResource(R.string.desc_performance_mode),
                    isChecked = enablePerformanceMode.value,
                    onCheckedChange = { enablePerformanceMode.value = it },
                    searchQuery = searchQuery
                )
            }
        }

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun SystemFilesTab(
            showKeyDialog: MutableState<Boolean>,
            showFirwmareDialog: MutableState<Boolean>,
            firmwareVersion: MutableState<String>,
            showDataResetDialog: MutableState<Boolean>,
            showDataImportDialog: MutableState<Boolean>,
            settingsViewModel: SettingsViewModel,
            mainViewModel: MainViewModel,
            searchQuery: String
        ) {
            val activity = LocalContext.current as? Activity
            val showAmiiboSlotDialog = remember { mutableStateOf(false) }
            val pendingSlot = remember { mutableStateOf(1) }

            val pickAmiiboLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null && activity != null) {
                    try {
                        activity.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: Exception) {}
                    val name = DocumentFile.fromSingleUri(activity, uri)?.name ?: "amiibo.bin"
                    val qs = QuickSettings(activity)
                    when (pendingSlot.value) {
                        1 -> { qs.amiibo1Uri = uri.toString(); qs.amiibo1Name = name }
                        2 -> { qs.amiibo2Uri = uri.toString(); qs.amiibo2Name = name }
                        3 -> { qs.amiibo3Uri = uri.toString(); qs.amiibo3Name = name }
                        4 -> { qs.amiibo4Uri = uri.toString(); qs.amiibo4Name = name }
                        5 -> { qs.amiibo5Uri = uri.toString(); qs.amiibo5Name = name }
                    }
                    qs.save()
                    Toast.makeText(activity, activity.getString(R.string.amiibo_saved_to_slot, pendingSlot.value), Toast.LENGTH_SHORT).show()
                }
            }

            SettingsCard(title = stringResource(R.string.settings_section_system_data), searchQuery = searchQuery) {
                SettingActionItem(
                    title = stringResource(R.string.system_firmware),
                    description = stringResource(R.string.installed_firmware_version, firmwareVersion.value),
                    searchQuery = searchQuery
                ) {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingActionItem(
                    title = stringResource(R.string.install_keys),
                    description = stringResource(R.string.desc_install_keys),
                    searchQuery = searchQuery
                ) {
                    FilledTonalIconButton(onClick = { showKeyDialog.value = true }) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = stringResource(R.string.action_install))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingActionItem(
                    title = stringResource(R.string.install_firmware),
                    description = stringResource(R.string.desc_install_firmware),
                    searchQuery = searchQuery
                ) {
                    FilledTonalIconButton(onClick = { showFirwmareDialog.value = true }) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = stringResource(R.string.action_install))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingActionItem(
                    title = stringResource(R.string.home_import_amiibo),
                    description = stringResource(R.string.desc_import_amiibo),
                    searchQuery = searchQuery
                ) {
                    FilledTonalIconButton(onClick = { showAmiiboSlotDialog.value = true }) {
                        Icon(Icons.Outlined.Nfc, contentDescription = stringResource(R.string.home_import_amiibo))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingActionItem(
                    title = stringResource(R.string.add_game_folder),
                    description = stringResource(R.string.desc_add_game_folder),
                    searchQuery = searchQuery
                ) {
                    FilledTonalIconButton(onClick = { settingsViewModel.openGameFolder() }) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingActionItem(
                    title = stringResource(R.string.select_updates_dlc_folder),
                    description = stringResource(R.string.desc_select_updates_dlc_folder),
                    searchQuery = searchQuery
                ) {
                    FilledTonalIconButton(onClick = { settingsViewModel.openUpdatesFolder() }) {
                        Icon(Icons.Default.FolderOpen, contentDescription = stringResource(R.string.action_select))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingActionItem(
                    title = stringResource(R.string.open_app_folder),
                    description = stringResource(R.string.desc_open_app_folder),
                    searchQuery = searchQuery
                ) {
                    FilledTonalIconButton(onClick = {
                        fun createIntent(action: String): Intent {
                            val intent = Intent(action)
                            intent.addCategory(Intent.CATEGORY_DEFAULT)
                            intent.data = DocumentsContract.buildRootUri(
                                DocumentProvider.AUTHORITY,
                                DocumentProvider.ROOT_ID
                            )
                            intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                            return intent
                        }
                        try {
                            mainViewModel.activity.startActivity(createIntent(Intent.ACTION_VIEW))
                            return@FilledTonalIconButton
                        } catch (_: ActivityNotFoundException) {}
                        try {
                            mainViewModel.activity.startActivity(createIntent("android.provider.action.BROWSE"))
                            return@FilledTonalIconButton
                        } catch (_: ActivityNotFoundException) {}
                        try {
                            mainViewModel.activity.startActivity(createIntent("com.google.android.documentsui"))
                            return@FilledTonalIconButton
                        } catch (_: ActivityNotFoundException) {}
                        try {
                            mainViewModel.activity.startActivity(createIntent("com.android.documentsui"))
                            return@FilledTonalIconButton
                        } catch (_: ActivityNotFoundException) {}
                    }) {
                        Icon(Icons.Default.Folder, contentDescription = stringResource(R.string.action_open))
                    }
                }
            }

            SettingsCard(title = stringResource(R.string.settings_section_app_data), searchQuery = searchQuery) {
                SettingActionItem(
                    title = stringResource(R.string.reinit_app_data),
                    description = stringResource(R.string.desc_reinit_app_data),
                    searchQuery = searchQuery
                ) {
                    FilledTonalIconButton(onClick = { showDataResetDialog.value = true }) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_reset))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingActionItem(
                    title = stringResource(R.string.import_app_data),
                    description = stringResource(R.string.desc_import_app_data),
                    searchQuery = searchQuery
                ) {
                    FilledTonalIconButton(onClick = { showDataImportDialog.value = true }) {
                        Icon(Icons.Default.Upload, contentDescription = stringResource(R.string.action_import))
                    }
                }
            }

            if (showAmiiboSlotDialog.value) {
                Dialog(onDismissRequest = { showAmiiboSlotDialog.value = false }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassPanel(shape = MaterialTheme.shapes.extraLarge, isPopup = true)
                    ) {
                        Column(modifier = Modifier.padding(24.dp)) {
                            Text(stringResource(R.string.home_import_amiibo), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 12.dp))
                            Text(stringResource(R.string.amiibo_choose_slot), modifier = Modifier.padding(bottom = 8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    pendingSlot.value = 1
                                    pickAmiiboLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                    showAmiiboSlotDialog.value = false
                                }) { Text(stringResource(R.string.amiibo_slot_1)) }
                                TextButton(onClick = {
                                    pendingSlot.value = 2
                                    pickAmiiboLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                    showAmiiboSlotDialog.value = false
                                }) { Text(stringResource(R.string.amiibo_slot_2)) }
                                TextButton(onClick = {
                                    pendingSlot.value = 3
                                    pickAmiiboLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                    showAmiiboSlotDialog.value = false
                                }) { Text(stringResource(R.string.amiibo_slot_3)) }
                            }
                            Row(modifier = Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    pendingSlot.value = 4
                                    pickAmiiboLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                    showAmiiboSlotDialog.value = false
                                }) { Text(stringResource(R.string.amiibo_slot_4)) }
                                TextButton(onClick = {
                                    pendingSlot.value = 5
                                    pickAmiiboLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                    showAmiiboSlotDialog.value = false
                                }) { Text(stringResource(R.string.amiibo_slot_5)) }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { showAmiiboSlotDialog.value = false }) { Text(stringResource(R.string.common_close)) }
                            }
                        }
                    }
                }
            }
        }

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun CpuTab(
            useNce: MutableState<Boolean>,
            enablePptc: MutableState<Boolean>,
            enableLowPowerPptc: MutableState<Boolean>,
            enableJitCacheEviction: MutableState<Boolean>,
            memoryManagerMode: MutableState<MemoryManagerMode>,
            searchQuery: String
        ) {
            SettingsCard(title = stringResource(R.string.settings_section_cpu_emulation), searchQuery = searchQuery) {
                SettingSwitchItem(
                    title = stringResource(R.string.nce_native_code_execution),
                    description = stringResource(R.string.desc_nce),
                    isChecked = useNce.value,
                    onCheckedChange = { useNce.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = "PPTC",
                    description = stringResource(R.string.desc_pptc),
                    isChecked = enablePptc.value,
                    onCheckedChange = { enablePptc.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.low_power_pptc),
                    description = stringResource(R.string.desc_low_power_pptc),
                    isChecked = enableLowPowerPptc.value,
                    onCheckedChange = { enableLowPowerPptc.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.jit_cache_eviction),
                    description = stringResource(R.string.desc_jit_cache_eviction),
                    isChecked = enableJitCacheEviction.value,
                    onCheckedChange = { enableJitCacheEviction.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                val modes = MemoryManagerMode.entries.toTypedArray()
                SettingSelectionItem(
                    title = stringResource(R.string.memory_manager_mode),
                    description = stringResource(R.string.desc_memory_manager_mode),
                    selectedValue = memoryManagerMode.value,
                    options = modes.toList(),
                    getDisplayText = { mode ->
                        when(mode) {
                            MemoryManagerMode.SoftwarePageTable -> stringResource(R.string.memory_manager_software)
                            MemoryManagerMode.HostMapped -> stringResource(R.string.memory_manager_host_fast)
                            MemoryManagerMode.HostMappedUnsafe -> stringResource(R.string.memory_manager_host_unchecked)
                        }
                    },
                    onOptionSelected = { mode -> memoryManagerMode.value = mode },
                    searchQuery = searchQuery
                )
            }
        }

        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun LoggingTab(
            enableStubLogs: MutableState<Boolean>,
            enableInfoLogs: MutableState<Boolean>,
            enableWarningLogs: MutableState<Boolean>,
            enableErrorLogs: MutableState<Boolean>,
            enableGuestLogs: MutableState<Boolean>,
            enableTraceLogs: MutableState<Boolean>,
            enableFsAccessLogs: MutableState<Boolean>,
            enableDebugLogs: MutableState<Boolean>,
            enableGraphicsLogs: MutableState<Boolean>,
            fsGlobalAccessLogMode: MutableState<Int>,
            mainViewModel: MainViewModel,
            searchQuery: String
        ) {
            SettingsCard(title = stringResource(R.string.settings_section_log_levels), searchQuery = searchQuery) {
                SettingSwitchItem(
                    title = stringResource(R.string.stub_logs),
                    description = stringResource(R.string.desc_stub_logs),
                    isChecked = enableStubLogs.value,
                    onCheckedChange = { enableStubLogs.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.info_logs),
                    description = stringResource(R.string.desc_info_logs),
                    isChecked = enableInfoLogs.value,
                    onCheckedChange = { enableInfoLogs.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.warning_logs),
                    description = stringResource(R.string.desc_warning_logs),
                    isChecked = enableWarningLogs.value,
                    onCheckedChange = { enableWarningLogs.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.error_logs),
                    description = stringResource(R.string.desc_error_logs),
                    isChecked = enableErrorLogs.value,
                    onCheckedChange = { enableErrorLogs.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.guest_logs),
                    description = stringResource(R.string.desc_guest_logs),
                    isChecked = enableGuestLogs.value,
                    onCheckedChange = { enableGuestLogs.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.trace_logs),
                    description = stringResource(R.string.desc_trace_logs),
                    isChecked = enableTraceLogs.value,
                    onCheckedChange = { enableTraceLogs.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.fs_access_logs),
                    description = stringResource(R.string.desc_fs_access_logs),
                    isChecked = enableFsAccessLogs.value,
                    onCheckedChange = { enableFsAccessLogs.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.debug_logs),
                    description = stringResource(R.string.desc_debug_logs),
                    isChecked = enableDebugLogs.value,
                    onCheckedChange = { enableDebugLogs.value = it },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingSwitchItem(
                    title = stringResource(R.string.graphics_logs),
                    description = stringResource(R.string.desc_graphics_logs),
                    isChecked = enableGraphicsLogs.value,
                    onCheckedChange = { enableGraphicsLogs.value = it },
                    searchQuery = searchQuery
                )
            }

            SettingsCard(title = stringResource(R.string.settings_section_advanced), searchQuery = searchQuery) {
                val fsGlobalAccessOptions = listOf(0, 1, 2, 3)
                SettingSelectionItem(
                    title = stringResource(R.string.fs_global_access_log_mode),
                    description = stringResource(R.string.desc_fs_global_access_log_mode),
                    selectedValue = fsGlobalAccessLogMode.value,
                    options = fsGlobalAccessOptions,
                    getDisplayText = { fsGlobalAccess -> fsGlobalAccess.toString() },
                    onOptionSelected = { fsGlobalAccess -> fsGlobalAccessLogMode.value = fsGlobalAccess },
                    searchQuery = searchQuery
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SettingActionItem(
                    title = stringResource(R.string.action_export_logs),
                    description = stringResource(R.string.desc_send_logs),
                    searchQuery = searchQuery
                ) {
                    FilledTonalIconButton(onClick = { mainViewModel.logging.requestExport() }) {
                        Icon(Icons.Default.Upload, contentDescription = stringResource(R.string.action_send))
                    }
                }
            }
        }
    }
}