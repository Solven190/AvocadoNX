package org.kenjinx.android.views

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.VideogameAsset
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import android.content.Context
import androidx.core.content.edit
import androidx.navigation.NavHostController
import androidx.preference.PreferenceManager
import kotlinx.coroutines.launch
import org.kenjinx.android.MainActivity
import org.kenjinx.android.R
import org.kenjinx.android.ui.theme.glassPanel
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.viewmodels.SettingsViewModel
import java.io.File

private const val FIRST_RUN_KEY = "first_run_completed"
private const val PAGE_COUNT = 3

// First-run flag (default SharedPreferences, same store as the settings)
fun isFirstRunCompleted(context: Context): Boolean =
    PreferenceManager.getDefaultSharedPreferences(context).getBoolean(FIRST_RUN_KEY, false)

fun markFirstRunCompleted(context: Context) {
    PreferenceManager.getDefaultSharedPreferences(context).edit {
        putBoolean(FIRST_RUN_KEY, true)
    }
}

private fun finishAndGoHome(navController: NavHostController, context: Context) {
    markFirstRunCompleted(context)
    navController.navigate("home") {
        popUpTo("welcome") { inclusive = true }
    }
}

class WelcomeViews {
    companion object {
        @Composable
        fun Main(navController: NavHostController, mainViewModel: MainViewModel) {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { PAGE_COUNT })
            val currentPage = pagerState.currentPage
            val isLastPage = currentPage == PAGE_COUNT - 1

            // Install step: a fresh SettingsViewModel, the same one Settings
            // uses, so the install dialogs behave exactly as they do there.
            val settingsViewModel = remember { SettingsViewModel(mainViewModel.activity) }
            val keysRefresh = remember { mutableIntStateOf(0) }
            val firmwareVersion = remember { mutableStateOf(mainViewModel.firmwareVersion) }
            val gamesRefresh = remember { mutableIntStateOf(0) }
            val showKeyDialog = remember { mutableStateOf(false) }
            val showFirmwareDialog = remember { mutableStateOf(false) }

            // Install dialogs (shared with Settings)
            KeyInstallDialog(
                settingsViewModel = settingsViewModel,
                showDialog = showKeyDialog,
                onInstalled = { keysRefresh.intValue++ },
            )
            FirmwareInstallDialog(
                settingsViewModel = settingsViewModel,
                showDialog = showFirmwareDialog,
                onInstalled = {
                    mainViewModel.refreshFirmwareVersion()
                    firmwareVersion.value = mainViewModel.firmwareVersion
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 24.dp),
            ) {
                // Skip for now (top-right, like the reference flow)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (!isLastPage) {
                        TextButton(
                            onClick = { finishAndGoHome(navController, context) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(text = stringResource(R.string.welcome_skip))
                        }
                    } else {
                        Spacer(modifier = Modifier.height(48.dp))
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { page ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        when (page) {
                            0 -> WelcomePage()
                            1 -> InstallPage(
                                mainViewModel = mainViewModel,
                                keysRefresh = keysRefresh.intValue,
                                firmwareVersion = firmwareVersion.value,
                                gamesRefresh = gamesRefresh.intValue,
                                onInstallKeys = { showKeyDialog.value = true },
                                onInstallFirmware = { showFirmwareDialog.value = true },
                                onChooseGames = {
                                    settingsViewModel.openGameFolder {
                                        gamesRefresh.intValue++
                                    }
                                },
                            )
                            else -> FinishPage(
                                keysInstalled = remember(keysRefresh.intValue) {
                                    File(MainActivity.AppPath + "/system/prod.keys").exists()
                                },
                                firmwareVersion = firmwareVersion.value,
                                gamesSet = remember(gamesRefresh.intValue) {
                                    mainViewModel.defaultGameFolderUri != null
                                },
                            )
                        }
                    }
                }
                PageIndicator(currentPage, PAGE_COUNT)
                Spacer(modifier = Modifier.height(16.dp))
                WelcomeActions(
                    isLastPage = isLastPage,
                    onPrimary = {
                        if (isLastPage) {
                            finishAndGoHome(navController, context)
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(currentPage + 1)
                            }
                        }
                    },
                    onBack = if (currentPage > 0) {
                        {
                            scope.launch {
                                pagerState.animateScrollToPage(currentPage - 1)
                            }
                        }
                    } else {
                        null
                    },
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

// Handheld illustration, built from theme colors (no app icon: the launcher
// icon renders too small to carry this screen).
@Composable
private fun ConsoleHero(modifier: Modifier = Modifier) {
    val scale = remember { Animatable(0.85f) }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        alpha.animateTo(1f, tween(500))
    }
    Box(
        modifier = modifier
            .size(width = 208.dp, height = 148.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            },
        contentAlignment = Alignment.Center,
    ) {
        // Body
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(16.dp, RoundedCornerShape(36.dp))
                .clip(RoundedCornerShape(36.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                )
        )
        // Shoulder buttons
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 8.dp, start = 36.dp)
                .size(width = 28.dp, height = 8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 36.dp)
                .size(width = 28.dp, height = 8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.55f))
        )
        // Screen
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 20.dp)
                .size(width = 88.dp, height = 60.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            // Plus on the screen
            Box(
                modifier = Modifier
                    .size(width = 8.dp, height = 28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        // D-pad
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.onPrimary)
            )
            Box(
                modifier = Modifier
                    .size(width = 12.dp, height = 36.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.onPrimary)
            )
        }
        // Action buttons
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary)
                )
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                )
            }
        }
    }
}

// Page 1: welcome
@Composable
private fun WelcomePage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        ConsoleHero()
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.welcome_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.welcome_page1_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.welcome_page1_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        FeatureRow(
            icon = Icons.Filled.GridView,
            title = stringResource(R.string.welcome_feature_library),
            description = stringResource(R.string.welcome_feature_library_desc),
        )
        FeatureRow(
            icon = Icons.Outlined.Memory,
            title = stringResource(R.string.welcome_feature_performance),
            description = stringResource(R.string.welcome_feature_performance_desc),
        )
        FeatureRow(
            icon = Icons.Outlined.VideogameAsset,
            title = stringResource(R.string.welcome_feature_controls),
            description = stringResource(R.string.welcome_feature_controls_desc),
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

// Page 2: install the required files, in order — keys, firmware, games.
@Composable
private fun InstallPage(
    mainViewModel: MainViewModel,
    keysRefresh: Int,
    firmwareVersion: String,
    gamesRefresh: Int,
    onInstallKeys: () -> Unit,
    onInstallFirmware: () -> Unit,
    onChooseGames: () -> Unit,
) {
    val keysInstalled = remember(keysRefresh) {
        File(MainActivity.AppPath + "/system/prod.keys").exists()
    }
    val gamesSet = remember(gamesRefresh) {
        mainViewModel.defaultGameFolderUri != null
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.welcome_page3_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.welcome_page3_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        InstallStepCard(
            step = 1,
            icon = Icons.Filled.VpnKey,
            title = stringResource(R.string.welcome_install_keys),
            description = stringResource(R.string.welcome_install_keys_desc),
            statusText = stringResource(
                if (keysInstalled) R.string.welcome_status_installed
                else R.string.welcome_status_missing
            ),
            statusReady = keysInstalled,
            actionLabel = stringResource(R.string.action_install),
            onAction = onInstallKeys,
        )
        InstallStepCard(
            step = 2,
            icon = Icons.Outlined.Memory,
            title = stringResource(R.string.welcome_install_firmware),
            description = stringResource(R.string.welcome_install_firmware_desc),
            statusText = if (firmwareVersion.isNotEmpty()) {
                stringResource(R.string.installed_firmware_version, firmwareVersion)
            } else {
                stringResource(R.string.welcome_status_missing)
            },
            statusReady = firmwareVersion.isNotEmpty(),
            actionLabel = stringResource(R.string.action_install),
            onAction = onInstallFirmware,
        )
        InstallStepCard(
            step = 3,
            icon = Icons.Filled.FolderOpen,
            title = stringResource(R.string.welcome_choose_games),
            description = stringResource(R.string.welcome_choose_games_desc),
            statusText = stringResource(
                if (gamesSet) R.string.welcome_status_set
                else R.string.welcome_status_not_set
            ),
            statusReady = gamesSet,
            actionLabel = stringResource(R.string.welcome_choose_folder),
            onAction = onChooseGames,
        )
        Spacer(modifier = Modifier.height(8.dp))
    }
}

// One install step: number badge, icon + title, description, status chip,
// and the action at the bottom-right.
@Composable
private fun InstallStepCard(
    step: Int,
    icon: ImageVector,
    title: String,
    description: String,
    statusText: String,
    statusReady: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Number badge
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = step.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                // Status chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (statusReady) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (statusReady) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (statusReady) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = onAction,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Text(text = actionLabel, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

// Page 3: finish
@Composable
private fun FinishPage(
    keysInstalled: Boolean,
    firmwareVersion: String,
    gamesSet: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        // Done mark
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        }
        Text(
            text = stringResource(R.string.welcome_finish_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.welcome_finish_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        // Summary
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanel(RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FinishSummaryRow(
                    label = stringResource(R.string.welcome_install_keys),
                    status = stringResource(
                        if (keysInstalled) R.string.welcome_status_installed
                        else R.string.welcome_status_missing
                    ),
                    ready = keysInstalled,
                )
                FinishSummaryRow(
                    label = stringResource(R.string.welcome_install_firmware),
                    status = if (firmwareVersion.isNotEmpty()) {
                        stringResource(R.string.installed_firmware_version, firmwareVersion)
                    } else {
                        stringResource(R.string.welcome_status_missing)
                    },
                    ready = firmwareVersion.isNotEmpty(),
                )
                FinishSummaryRow(
                    label = stringResource(R.string.welcome_choose_games),
                    status = stringResource(
                        if (gamesSet) R.string.welcome_status_set
                        else R.string.welcome_status_not_set
                    ),
                    ready = gamesSet,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun FinishSummaryRow(label: String, status: String, ready: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(
                    if (ready) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = status,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

// Feature row with glass icon tile
@Composable
private fun FeatureRow(icon: ImageVector, title: String, description: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .glassPanel(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Animated page indicator
@Composable
private fun PageIndicator(currentPage: Int, pageCount: Int) {
    val indicatorDescription = stringResource(
        R.string.welcome_page_indicator,
        currentPage + 1,
        pageCount,
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = indicatorDescription
            },
    ) {
        repeat(pageCount) { index ->
            val isActive = index == currentPage
            val width by animateDpAsState(
                targetValue = if (isActive) 24.dp else 8.dp,
                label = "dot width",
            )
            val color by animateColorAsState(
                targetValue = if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                label = "dot color",
            )
            Box(
                modifier = Modifier
                    .size(width = width, height = 8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}

// Primary and secondary actions
@Composable
private fun WelcomeActions(
    isLastPage: Boolean,
    onPrimary: () -> Unit,
    onBack: (() -> Unit)?,
) {
    Button(
        onClick = onPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Text(
            text = if (isLastPage) {
                stringResource(R.string.welcome_open_library)
            } else {
                stringResource(R.string.welcome_next)
            },
        )
    }
    if (onBack != null) {
        TextButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp),
        ) {
            Text(text = stringResource(R.string.action_back))
        }
    }
}
