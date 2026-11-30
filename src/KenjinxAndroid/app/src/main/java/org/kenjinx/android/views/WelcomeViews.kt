package org.kenjinx.android.views

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Schedule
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.content.Context
import android.os.Build
import android.os.Environment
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

// All-files access (Android 11+); below that, storage works without it.
private fun hasFileAccess(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
    else true

class WelcomeViews {
    companion object {
        @Composable
        fun Main(navController: NavHostController, mainViewModel: MainViewModel) {
            val context = LocalContext.current
            var currentPage by remember { mutableIntStateOf(0) }
            val isLastPage = currentPage == PAGE_COUNT - 1

            // Install step: a fresh SettingsViewModel, the same one Settings
            // uses, so the install dialogs behave exactly as they do there.
            val settingsViewModel = remember { SettingsViewModel(mainViewModel.activity) }
            val keysRefresh = remember { mutableIntStateOf(0) }
            val firmwareVersion = remember { mutableStateOf(mainViewModel.firmwareVersion) }
            val gamesRefresh = remember { mutableIntStateOf(0) }
            val accessGranted = remember(mainViewModel.resumeTick) { hasFileAccess() }
            val keysInstalled = remember(keysRefresh.intValue) {
                File(MainActivity.AppPath + "/system/prod.keys").exists()
            }
            val gamesSet = remember(gamesRefresh.intValue) {
                mainViewModel.defaultGameFolderUri != null
            }
            // Next on the install page stays hidden until every required
            // file is in place; Skip (top right) still leaves the flow.
            val installComplete = accessGranted && keysInstalled &&
                firmwareVersion.value.isNotEmpty() && gamesSet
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

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
                            )
                        )
                    ),
            ) {
                // Decorative orbs
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset((-40).dp, (-40).dp)
                        .size(180.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.09f))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(40.dp, 40.dp)
                        .size(220.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f))
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .displayCutoutPadding()
                        .padding(horizontal = 24.dp),
                ) {
                    // Top row: back on the left, skip on the right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (currentPage > 0) {
                            TextButton(
                                onClick = { currentPage-- },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text(text = stringResource(R.string.action_back))
                            }
                        } else {
                            Spacer(modifier = Modifier.width(96.dp))
                        }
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
                    // Panel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .glassPanel(RoundedCornerShape(32.dp)),
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                Crossfade(
                                    targetState = currentPage,
                                    animationSpec = tween(220),
                                ) { page ->
                                    when (page) {
                                        0 -> WelcomePage()
                                        1 -> InstallPage(
                                            keysInstalled = keysInstalled,
                                            firmwareVersion = firmwareVersion.value,
                                            gamesSet = gamesSet,
                                            accessGranted = accessGranted,
                                            onInstallKeys = { showKeyDialog.value = true },
                                            onInstallFirmware = { showFirmwareDialog.value = true },
                                            onChooseGames = {
                                                settingsViewModel.openGameFolder {
                                                    gamesRefresh.intValue++
                                                }
                                            },
                                            onGrantAccess = {
                                                mainViewModel.activity.storageHelper?.storage?.requestFullStorageAccess()
                                            },
                                        )
                                        else -> FinishPage(
                                            keysInstalled = keysInstalled,
                                            firmwareVersion = firmwareVersion.value,
                                            gamesSet = gamesSet,
                                            accessGranted = accessGranted,
                                            onBackToSetup = { currentPage = 1 },
                                        )
                                    }
                                }
                            }
                            PageIndicator(currentPage, PAGE_COUNT)
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    val showNext = currentPage != 1 || installComplete
                    WelcomeActions(
                        isLastPage = isLastPage,
                        showPrimary = showNext,
                        hint = if (showNext) null
                        else stringResource(R.string.welcome_complete_to_continue),
                        onPrimary = {
                            if (isLastPage) {
                                finishAndGoHome(navController, context)
                            } else {
                                currentPage++
                            }
                        },
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

// Hero illustration (res/drawable/welcome_hero.png): a real handheld
// illustration that sits on the dark background, like the reference
// emulators do, instead of a drawn stand-in.
@Composable
private fun WelcomeHero(modifier: Modifier = Modifier) {
    val scale = remember { Animatable(0.85f) }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        alpha.animateTo(1f, tween(500))
    }
    Image(
        painter = painterResource(R.drawable.welcome_hero),
        contentDescription = null,
        modifier = modifier
            .size(128.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            },
    )
}

// Page 1: welcome
@Composable
private fun WelcomePage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        WelcomeHero()
        Text(
            text = stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.welcome_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.welcome_piracy),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center,
        )
    }
}

// Page 2: install the required files, in order: file access, keys,
// firmware, games.
@Composable
private fun InstallPage(
    keysInstalled: Boolean,
    firmwareVersion: String,
    gamesSet: Boolean,
    accessGranted: Boolean,
    onInstallKeys: () -> Unit,
    onInstallFirmware: () -> Unit,
    onChooseGames: () -> Unit,
    onGrantAccess: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.welcome_page3_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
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
            icon = Icons.Filled.FolderShared,
            title = stringResource(R.string.welcome_file_access),
            description = stringResource(R.string.welcome_file_access_desc),
            statusText = stringResource(
                if (accessGranted) R.string.welcome_status_granted
                else R.string.welcome_status_not_granted
            ),
            statusReady = accessGranted,
            actionLabel = stringResource(R.string.welcome_grant_access),
            onAction = onGrantAccess,
            showAction = !accessGranted,
        )
        InstallStepCard(
            step = 2,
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
            showAction = !keysInstalled,
        )
        InstallStepCard(
            step = 3,
            icon = Icons.Outlined.Memory,
            title = stringResource(R.string.welcome_install_firmware),
            description = stringResource(R.string.welcome_install_firmware_desc),
            // The chip shows the version alone.
            statusText = if (firmwareVersion.isNotEmpty()) {
                firmwareVersion
            } else {
                stringResource(R.string.welcome_status_missing)
            },
            statusReady = firmwareVersion.isNotEmpty(),
            actionLabel = stringResource(R.string.action_install),
            onAction = onInstallFirmware,
            showAction = firmwareVersion.isEmpty(),
        )
        InstallStepCard(
            step = 4,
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
            showAction = !gamesSet,
        )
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
    showAction: Boolean = true,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(RoundedCornerShape(28.dp))
            .padding(horizontal = 20.dp, vertical = 18.dp)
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
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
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
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (showAction) {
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
}

// Page 3: finish
@Composable
private fun FinishPage(
    keysInstalled: Boolean,
    firmwareVersion: String,
    gamesSet: Boolean,
    accessGranted: Boolean,
    onBackToSetup: () -> Unit,
) {
    val allReady = accessGranted && keysInstalled &&
        firmwareVersion.isNotEmpty() && gamesSet
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Done mark (or a pending mark while steps are still missing)
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (allReady) Icons.Filled.Check
                else Icons.Outlined.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        }
        Text(
            text = stringResource(
                if (allReady) R.string.welcome_finish_title
                else R.string.welcome_finish_missing_title
            ),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(
                if (allReady) R.string.welcome_finish_body
                else R.string.welcome_finish_missing_body
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        // Summary
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanel(RoundedCornerShape(28.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FinishSummaryRow(
                    label = stringResource(R.string.welcome_file_access),
                    status = stringResource(
                        if (accessGranted) R.string.welcome_status_granted
                        else R.string.welcome_status_not_granted
                    ),
                    ready = accessGranted,
                )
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
        if (!allReady) {
            Button(
                onClick = onBackToSetup,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(24.dp),
            ) {
                Text(
                    text = stringResource(R.string.welcome_back_to_setup),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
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

// Primary action
@Composable
private fun WelcomeActions(
    isLastPage: Boolean,
    showPrimary: Boolean,
    hint: String?,
    onPrimary: () -> Unit,
) {
    if (showPrimary) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Button(
                onClick = onPrimary,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
            ) {
                Text(
                    text = if (isLastPage) {
                        stringResource(R.string.welcome_open_library)
                    } else {
                        stringResource(R.string.welcome_next)
                    },
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    } else if (hint != null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
