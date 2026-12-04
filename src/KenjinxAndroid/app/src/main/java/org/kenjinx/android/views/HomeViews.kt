package org.kenjinx.android.views

import org.kenjinx.android.R

import android.app.Activity
import android.content.Intent
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VideogameAsset
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import androidx.navigation.NavHostController
import com.anggrayudi.storage.extension.launchOnUiThread
import java.util.Base64
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.kenjinx.android.viewmodels.FileType
import org.kenjinx.android.viewmodels.GameModel
import org.kenjinx.android.viewmodels.HomeViewModel
import org.kenjinx.android.viewmodels.QuickSettings
import org.kenjinx.android.widgets.SimpleAlertDialog
import org.kenjinx.android.ShortcutUtils
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.documentfile.provider.DocumentFile

import org.kenjinx.android.ui.theme.glassPanel

// Touch controls
import org.kenjinx.android.input.melo.MeloLayoutEditor
import org.kenjinx.android.input.melo.MeloLayoutStore

import androidx.compose.ui.res.stringResource

class HomeViews {
    companion object {
        const val ListImageSize = 150
        const val GridImageSize = 300

        // -- Helper for Shortcut Flow
        private fun resolveGameUri(gm: GameModel): Uri? = gm.file.uri

        private fun decodeGameIcon(gm: GameModel): Bitmap? {
            return try {
                val b64 = gm.icon ?: return null
                val bytes = Base64.getDecoder().decode(b64)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Throwable) {
                null
            }
        }

        @Composable
        private fun HomeBottomBar(
            userPicture: ByteArray?,
            onSettingsClick: () -> Unit,
            onLibraryClick: () -> Unit,
            onUserClick: () -> Unit
        ) {
            val avatar = remember(userPicture) {
                userPicture?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .glassPanel(shape = RoundedCornerShape(28.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HomeBottomBarItem(
                            label = stringResource(R.string.settings_title),
                            selected = false,
                            onClick = onSettingsClick
                        ) { tint ->
                            Icon(
                                Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.settings_title),
                                modifier = Modifier.size(24.dp),
                                tint = tint
                            )
                        }
                        HomeBottomBarItem(
                            label = stringResource(R.string.nav_library),
                            selected = true,
                            onClick = onLibraryClick
                        ) { tint ->
                            Icon(
                                LibraryGridIcon,
                                contentDescription = stringResource(R.string.nav_library),
                                modifier = Modifier.size(24.dp),
                                tint = tint
                            )
                        }
                        HomeBottomBarItem(
                            label = stringResource(R.string.nav_user),
                            selected = false,
                            onClick = onUserClick
                        ) { tint ->
                            if (avatar != null) {
                                Image(
                                    bitmap = avatar,
                                    contentDescription = stringResource(R.string.home_user_image_desc),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    Icons.Outlined.Person,
                                    contentDescription = stringResource(R.string.nav_user),
                                    modifier = Modifier.size(24.dp),
                                    tint = tint
                                )
                            }
                        }
                    }
                }
            }
        }

        @Composable
        private fun HomeBottomBarItem(
            label: String,
            selected: Boolean,
            onClick: () -> Unit,
            icon: @Composable (tint: Color) -> Unit
        ) {
            val contentColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                        else Color.Transparent
                    )
                    .clickable(onClick = onClick)
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                icon(contentColor)
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        @Composable
        private fun GameActionMenu(
            anchor: IntRect,
            groups: List<List<GameMenuAction>>,
            onDismissRequest: () -> Unit
        ) {
            val margin = with(LocalDensity.current) { 8.dp.roundToPx() }
            val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.8f).dp
            val screenHeightPx = with(LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
            val originY = if (anchor.center.y < screenHeightPx / 2) 0f else 1f
            val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }

            Popup(
                popupPositionProvider = remember(anchor, margin) {
                    GameMenuPositionProvider(anchor, margin)
                },
                onDismissRequest = onDismissRequest,
                properties = PopupProperties(focusable = true)
            ) {
                AnimatedVisibility(
                    visibleState = visibleState,
                    enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) + scaleIn(
                        initialScale = 0.9f,
                        transformOrigin = TransformOrigin(0.5f, originY),
                        animationSpec = tween(260, easing = FastOutSlowInEasing)
                    ),
                    exit = fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .width(250.dp)
                            .heightIn(max = maxHeight)
                            .glassPanel(shape = RoundedCornerShape(20.dp), isPopup = true)
                    ) {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                            groups.forEachIndexed { groupIndex, group ->
                                if (groupIndex > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                    )
                                }
                                group.forEachIndexed { actionIndex, action ->
                                    if (actionIndex > 0) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                        )
                                    }
                                    GameMenuRow(action)
                                }
                            }
                        }
                    }
                }
            }
        }

        @Composable
        private fun GameMenuRow(action: GameMenuAction) {
            val colors = MaterialTheme.colorScheme
            val contentColor = when {
                action.highlighted -> colors.primary
                action.destructive -> colors.error
                else -> colors.onSurface
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = action.onClick)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    action.icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = contentColor
                )
            }
        }

        @OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
        @Composable
        fun Home(
            viewModel: HomeViewModel = HomeViewModel(),
            navController: NavHostController? = null,
            isPreview: Boolean = false
        ) {
            viewModel.ensureReloadIfNecessary()
            val showAppActions = remember { mutableStateOf(false) }
            val showLoading = remember { mutableStateOf(false) }
            val showError = remember { mutableStateOf("") }
            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(showError.value) {
                if (showError.value.isNotEmpty()) {
                    snackbarHostState.showSnackbar(showError.value)
                    showError.value = ""
                }
            }
            val selectedModel = remember { mutableStateOf(viewModel.mainViewModel?.selected) }
            val query = remember { mutableStateOf("") }
            var refreshUser by remember { mutableStateOf(true) }
            var areBarsVisible by remember { mutableStateOf(true) }
            val isNavigating = remember { mutableStateOf(false) }
            val menuAnchor = remember { mutableStateOf<IntRect?>(null) }
            val gridState = rememberLazyGridState()
            val listState = rememberLazyListState()
            val coroutineScope = rememberCoroutineScope()
            val listFitsScreen by remember {
                derivedStateOf {
                    !gridState.canScrollBackward && !gridState.canScrollForward &&
                        !listState.canScrollBackward && !listState.canScrollForward
                }
            }
            LaunchedEffect(listFitsScreen) {
                if (listFitsScreen) areBarsVisible = true
            }

            // Amiibo slot picker state
            val showAmiiboSlotDialog = remember { mutableStateOf(false) }
            val pendingSlot = remember { mutableStateOf(1) }

            // Per-game settings UI state
            val openPerGameSettingsDialog = remember { mutableStateOf(false) }
    val openMeloLayoutEditor = remember { mutableStateOf(false) }
            val dialogGame = remember { mutableStateOf<GameModel?>(null) }


            val activity = LocalContext.current as? Activity

            // Shortcut Dialog State
            val showShortcutDialog = remember { mutableStateOf(false) }
            val shortcutName = remember { mutableStateOf("") }

            val context = LocalContext.current

            // Amiibo Launcher (OpenDocument)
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

            // Launcher for "Custom icon" (OpenDocument)
            val pickImageLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                val gm = dialogGame.value
                if (uri != null && gm != null && activity != null) {
                    val bmp = runCatching {
                        context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()

                    val label = shortcutName.value.ifBlank { gm.titleName ?: activity.getString(R.string.shortcut_default_label) }
                    val gameUri = resolveGameUri(gm)
                    if (gameUri != null) {
                        ShortcutUtils.persistReadWrite(activity, gameUri)

                        ShortcutUtils.pinShortcutForGame(
                            activity = activity,
                            gameUri = gameUri,
                            label = label,
                            iconBitmap = bmp
                        ) {

                        }
                    } else {
                        showError.value = activity.getString(R.string.shortcut_failed_no_uri)
                    }
                }
            }

            val nestedScrollConnection = remember {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        if (available.y < -1) areBarsVisible = false
                        if (available.y > 1) areBarsVisible = true
                        return Offset.Zero
                    }
                }
            }

            val navigateTo: (String) -> Unit = { route ->
                if (!isNavigating.value) {
                    isNavigating.value = true
                    val currentRoute = navController?.currentDestination?.route
                    if (currentRoute != route) {
                        navController?.navigate(route) {
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                    CoroutineScope(Dispatchers.Main).launch {
                        delay(500)
                        isNavigating.value = false
                    }
                }
            }

            val dismissAppActions = {
                showAppActions.value = false
                selectedModel.value = null
                viewModel.mainViewModel?.selected = null
            }

            val userPicture = if (refreshUser) {
                viewModel.mainViewModel?.userViewModel?.openedUser?.userPicture?.takeIf { it.isNotEmpty() }
            } else {
                null
            }

            // --- Box around scaffold
            Box(Modifier.fillMaxSize()) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                        ) {
                            AnimatedVisibility(
                                visible = areBarsVisible,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.nav_library),
                                        style = MaterialTheme.typography.headlineLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    LibrarySearchField(
                                        query = query.value,
                                        onQueryChange = { query.value = it },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    },
                    bottomBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            AnimatedVisibility(
                                visible = areBarsVisible,
                                enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                                exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                            ) {
                                HomeBottomBar(
                                    userPicture = userPicture,
                                    onSettingsClick = { navigateTo("settings") },
                                    onLibraryClick = {
                                        query.value = ""
                                        coroutineScope.launch {
                                            val isGridLayout = viewModel.activity?.let { QuickSettings(it).isGrid } == true
                                            if (isGridLayout) {
                                                gridState.animateScrollToItem(0)
                                            } else {
                                                listState.animateScrollToItem(0)
                                            }
                                        }
                                    },
                                    onUserClick = { navigateTo("user") }
                                )
                            }
                        }
                    }
                ) { contentPadding ->
                    Column(modifier = Modifier.padding(contentPadding)) {
                        val list = remember { viewModel.gameList }
                        val isLoading = remember { viewModel.isLoading }

                        PullToRefreshBox(
                            isRefreshing = isLoading.value,
                            onRefresh = {
                                viewModel.requestReload()
                                viewModel.ensureReloadIfNecessary()
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(nestedScrollConnection)
                        ) {
                            viewModel.filter(query.value)

                            if (!isPreview) {
                                val settings = QuickSettings(viewModel.activity!!)
                                if (isLoading.value && list.isEmpty()) {
                                    LibraryShimmer(isGrid = settings.isGrid)
                                } else if (list.isEmpty()) {
                                    LibraryEmptyState(
                                        isSearching = query.value.trim().isNotEmpty(),
                                        onClearSearch = { query.value = "" },
                                        onOpenSettings = { navigateTo("settings") },
                                    )
                                } else if (settings.isGrid) {
                                    val size = GridImageSize / Resources.getSystem().displayMetrics.density
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = (size + 4).dp),
                                        state = gridState,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        items(list) {
                                            GridGameItem(
                                                it,
                                                viewModel,
                                                showAppActions,
                                                showLoading,
                                                selectedModel,
                                                showError,
                                                menuAnchor
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(Modifier.fillMaxSize(), state = listState) {
                                        items(list) {
                                            Box(modifier = Modifier.animateItem()) {
                                                ListGameItem(
                                                    it,
                                                    viewModel,
                                                    showAppActions,
                                                    showLoading,
                                                    selectedModel,
                                                    showError,
                                                    menuAnchor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SimpleAlertDialog.Loading(showDialog = showLoading)

                    // Amiibo slot chooser dialog (outside of game)
                    if (showAmiiboSlotDialog.value) {
                        AlertDialog(
                            onDismissRequest = { showAmiiboSlotDialog.value = false },
                            title = { Text(stringResource(R.string.home_import_amiibo)) },
                            text = {
                                Column {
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
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showAmiiboSlotDialog.value = false }) { Text(stringResource(R.string.common_close)) }
                            }
                        )
                    }
                }

                if (viewModel.mainViewModel?.loadGameModel?.value != null)
                    LaunchedEffect(viewModel.mainViewModel.loadGameModel.value) {
                        val gm = viewModel.mainViewModel.loadGameModel.value
                        if (gm != null && viewModel.mainViewModel.bootPath.value ==
                            "gameItem_${gm.titleName}"
                        ) {
                            viewModel.mainViewModel.bootPath.value = null

                            thread {
                                showLoading.value = true

                                // Push cheats before starting (Auto-start path)
                                val tId = gm.titleId ?: ""
                                val act = viewModel.activity

                                val success = viewModel.mainViewModel.loadGame(
                                    gm,
                                    true,
                                    viewModel.mainViewModel.forceNceAndPptc.value
                                )
                                if (success == 1) {
                                    launchOnUiThread {
                                        viewModel.mainViewModel.navigateToGame()
                                    }
                                } else {
                                    if (success == -2)
                                        showError.value = act?.getString(R.string.home_error_loading_update) ?: ""
                                    else
                                        showError.value = act?.getString(R.string.home_error_loading_game) ?: ""
                                    gm.close()
                                }
                                showLoading.value = false
                            }
                        }
                    }

                if (showAppActions.value) {
                    val anchorBounds = menuAnchor.value
                    if (anchorBounds != null) {
                        GameActionMenu(
                            anchor = anchorBounds,
                            onDismissRequest = dismissAppActions,
                            groups = listOf(
                                listOf(
                                    GameMenuAction(
                                        label = stringResource(R.string.action_start_game),
                                        icon = Icons.Filled.PlayArrow,
                                        highlighted = true,
                                        onClick = {
                                            val gmSel = viewModel.mainViewModel?.selected
                                            dismissAppActions()
                                            if (gmSel != null) {

                                                // Press the cheat buttons before starting (Run button).
                                                val tId = gmSel.titleId ?: ""
                                                val act = viewModel.activity

                                                thread {
                                                    showLoading.value = true
                                                    val success = viewModel.mainViewModel?.loadGame(
                                                        gmSel
                                                    ) ?: 0
                                                    if (success == 1) {
                                                        launchOnUiThread {
                                                            viewModel.mainViewModel?.navigateToGame()
                                                        }
                                                    } else {
                                                        if (success == -2)
                                                            showError.value =
                                                                act?.getString(R.string.home_error_loading_update) ?: ""
                                                        else
                                                            showError.value =
                                                                act?.getString(R.string.home_error_loading_game) ?: ""
                                                        gmSel.close()
                                                    }
                                                    showLoading.value = false
                                                }
                                            }
                                        }
                                    )
                                ),
                                listOf(
                                    GameMenuAction(
                                        label = stringResource(R.string.menu_manage_updates),
                                        icon = Icons.Filled.Refresh,
                                        onClick = {
                                            val gm = viewModel.mainViewModel?.selected
                                            dismissAppActions()
                                            val act = viewModel.activity
                                            if (gm != null && !gm.titleId.isNullOrEmpty() && act != null) {
                                                navigateTo("updates")
                                            } else {
                                                showError.value = act?.getString(R.string.home_no_title_selected) ?: ""
                                            }
                                        }
                                    ),
                                    GameMenuAction(
                                        label = stringResource(R.string.menu_manage_dlc),
                                        icon = DlcIcon,
                                        onClick = {
                                            val gm = viewModel.mainViewModel?.selected
                                            dismissAppActions()
                                            val act = viewModel.activity
                                            if (gm != null && !gm.titleId.isNullOrEmpty() && act != null) {
                                                navigateTo("dlc")
                                            } else {
                                                showError.value = act?.getString(R.string.home_no_title_selected) ?: ""
                                            }
                                        }
                                    ),
                                    // Manage Cheats
                                    GameMenuAction(
                                        label = stringResource(R.string.menu_manage_cheats),
                                        icon = Icons.Filled.Star,
                                        onClick = {
                                            val gm = viewModel.mainViewModel?.selected
                                            dismissAppActions()
                                            val act = viewModel.activity
                                            if (gm != null && !gm.titleId.isNullOrEmpty() && act != null) {
                                                navigateTo("cheats")
                                            } else {
                                                showError.value = act?.getString(R.string.home_no_title_selected) ?: ""
                                            }
                                        }
                                    ),
                                    // Manage Mods
                                    GameMenuAction(
                                        label = stringResource(R.string.menu_manage_mods),
                                        icon = Icons.Filled.Build,
                                        onClick = {
                                            val gm = viewModel.mainViewModel?.selected
                                            dismissAppActions()
                                            val act = viewModel.activity
                                            if (gm != null && !gm.titleId.isNullOrEmpty() && act != null) {
                                                navigateTo("mods")
                                            } else {
                                                showError.value = act?.getString(R.string.home_no_title_selected) ?: ""
                                            }
                                        }
                                    ),
                                    GameMenuAction(
                                        label = stringResource(R.string.menu_manage_saves),
                                        icon = SaveIcon,
                                        onClick = {
                                            val gm = viewModel.mainViewModel?.selected
                                            dismissAppActions()
                                            val act = viewModel.activity
                                            if (gm != null && !gm.titleId.isNullOrEmpty() && act != null) {
                                                navigateTo("saves")
                                            } else {
                                                showError.value = act?.getString(R.string.home_no_title_selected) ?: ""
                                            }
                                        }
                                    ),
                                    GameMenuAction(
                                        label = stringResource(R.string.menu_per_game_settings),
                                        icon = Icons.Filled.Settings,
                                        onClick = {
                                            val gm = viewModel.mainViewModel?.selected
                                            dialogGame.value = gm
                                            dismissAppActions()
                                            val act = viewModel.activity
                                            if (gm != null && !gm.titleId.isNullOrEmpty() && act != null) {
                                                openPerGameSettingsDialog.value = true
                                            } else {
                                                showError.value = act?.getString(R.string.home_no_title_selected) ?: ""
                                            }
                                        }
                                    ),
                                    GameMenuAction(
                                        label = stringResource(R.string.melo_edit_layout),
                                        icon = Icons.Outlined.VideogameAsset,
                                        onClick = {
                                            val gm = viewModel.mainViewModel?.selected
                                            dialogGame.value = gm
                                            dismissAppActions()
                                            val act = viewModel.activity
                                            if (gm != null && !gm.titleId.isNullOrEmpty() && act != null) {
                                                openMeloLayoutEditor.value = true
                                            } else {
                                                showError.value = act?.getString(R.string.home_no_title_selected) ?: ""
                                            }
                                        }
                                    )
                                ),
                                listOf(
                                    // Create Shortcut
                                    GameMenuAction(
                                        label = stringResource(R.string.shortcut_dialog_title),
                                        icon = Icons.Filled.Add,
                                        onClick = {
                                            val gm = viewModel.mainViewModel?.selected
                                            dialogGame.value = gm
                                            dismissAppActions()
                                            if (gm != null) {
                                                shortcutName.value = gm.titleName ?: ""
                                                showShortcutDialog.value = true
                                            }
                                        }
                                    )
                                ),
                                listOf(
                                    GameMenuAction(
                                        label = stringResource(R.string.menu_clear_pptc_cache),
                                        icon = Icons.Filled.Clear,
                                        destructive = true,
                                        onClick = {
                                            val titleId = viewModel.mainViewModel?.selected?.titleId ?: ""
                                            dismissAppActions()
                                            viewModel.mainViewModel?.clearPptcCache(titleId)
                                        }
                                    ),
                                    GameMenuAction(
                                        label = stringResource(R.string.menu_purge_shader_cache),
                                        icon = Icons.Filled.Clear,
                                        destructive = true,
                                        onClick = {
                                            val titleId = viewModel.mainViewModel?.selected?.titleId ?: ""
                                            dismissAppActions()
                                            viewModel.mainViewModel?.purgeShaderCache(titleId)
                                        }
                                    ),
                                    GameMenuAction(
                                        label = stringResource(R.string.menu_delete_all_cache),
                                        icon = Icons.Filled.Delete,
                                        destructive = true,
                                        onClick = {
                                            val titleId = viewModel.mainViewModel?.selected?.titleId ?: ""
                                            dismissAppActions()
                                            viewModel.mainViewModel?.deleteCache(titleId)
                                        }
                                    )
                                )
                            )
                        )
                    }
                }

                // --- Per-game settings Dialog ---
                if (openPerGameSettingsDialog.value) {
                    val gm = dialogGame.value
                    val act = viewModel.activity
                    val titleId = gm?.titleId
                    if (!titleId.isNullOrEmpty() && act != null) {
                        PerGameSettingsDialog(
                            titleId = titleId,
                            gameTitle = gm.titleName,
                            activity = act,
                            onDismiss = { openPerGameSettingsDialog.value = false }
                        )
                    }
                }

                // --- Per-game controller layout editor ---
                if (openMeloLayoutEditor.value) {
                    val gm = dialogGame.value
                    val act = viewModel.activity
                    val titleId = gm?.titleId
                    if (!titleId.isNullOrEmpty() && act != null) {
                        MeloLayoutEditorDialog(
                            titleId = titleId,
                            gameTitle = gm.titleName,
                            activity = act,
                            onDismiss = { openMeloLayoutEditor.value = false }
                        )
                    }
                }

                // --- Shortcut Dialog
                if (showShortcutDialog.value) {
                    val gm = dialogGame.value
                    AlertDialog(
                        onDismissRequest = { showShortcutDialog.value = false },
                        title = { Text(stringResource(R.string.shortcut_dialog_title)) },
                        text = {
                            Column {
                                val shortcutState = rememberTextFieldState(initialText = shortcutName.value)
                                LaunchedEffect(shortcutName.value) {
                                    if (shortcutState.text.toString() != shortcutName.value) {
                                        shortcutState.edit { replace(0, length, shortcutName.value) }
                                    }
                                }
                                LaunchedEffect(shortcutState) {
                                    snapshotFlow { shortcutState.text.toString() }.collect { text ->
                                        if (text != shortcutName.value) shortcutName.value = text
                                    }
                                }
                                OutlinedTextField(
                                    state = shortcutState,
                                    label = { Text(stringResource(R.string.shortcut_name_label)) },
                                    lineLimits = TextFieldLineLimits.SingleLine
                                )
                                Text(
                                    text = stringResource(R.string.shortcut_choose_icon),
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                ) {
                                    TextButton(onClick = {
                                        // App icon (Grid image)
                                        if (gm != null && activity != null) {
                                            val gameUri = resolveGameUri(gm)
                                            if (gameUri != null) {
                                                // Persist rights for the game file
                                                ShortcutUtils.persistReadWrite(activity, gameUri)

                                                val bmp = decodeGameIcon(gm)
                                                val label = shortcutName.value.ifBlank { gm.titleName ?: activity.getString(R.string.shortcut_default_label) }

                                                ShortcutUtils.pinShortcutForGame(
                                                    activity = activity,
                                                    gameUri = gameUri,
                                                    label = label,
                                                    iconBitmap = bmp
                                                ) { }
                                                showShortcutDialog.value = false
                                            } else {
                                                showShortcutDialog.value = false
                                            }
                                        } else {
                                            showShortcutDialog.value = false
                                        }
                                    }) { Text(stringResource(R.string.shortcut_app_icon)) }

                                    TextButton(onClick = {
                                        // Custom icon: open picker
                                        pickImageLauncher.launch(arrayOf("image/*"))
                                        showShortcutDialog.value = false
                                    }) { Text(stringResource(R.string.shortcut_custom_icon)) }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showShortcutDialog.value = false }) {
                                Text(stringResource(R.string.common_close))
                            }
                        }
                    )
                }
            } // End of box
        }

        @OptIn(ExperimentalFoundationApi::class)
        @Composable
        fun ListGameItem(
            gameModel: GameModel,
            viewModel: HomeViewModel,
            showAppActions: MutableState<Boolean>,
            showLoading: MutableState<Boolean>,
            selectedModel: MutableState<GameModel?>,
            showError: MutableState<String>,
            menuAnchor: MutableState<IntRect?>
        ) {
            remember { selectedModel }
            val selectionColor =
                if (selectedModel.value == gameModel) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent

            var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .glassPanel(shape = MaterialTheme.shapes.medium)
                    .onGloballyPositioned { coordinates = it }
                    .combinedClickable(
                        onClick = {
                            if (viewModel.mainViewModel?.selected != null) {
                                showAppActions.value = false
                                viewModel.mainViewModel.apply { selected = null }
                                selectedModel.value = null
                            } else if (gameModel.titleId.isNullOrEmpty()
                                || gameModel.titleId != "0000000000000000"
                                || gameModel.type == FileType.Nro
                            ) {
                                thread {
                                    showLoading.value = true

                                    // Push the cheats before starting
                                    val tId = gameModel.titleId ?: ""
                                    val act = viewModel.activity

                                    val success = viewModel.mainViewModel?.loadGame(gameModel) ?: false
                                    if (success == 1) {
                                        launchOnUiThread { viewModel.mainViewModel?.navigateToGame() }
                                    } else {
                                        if (success == -2)
                                            showError.value =
                                                act?.getString(R.string.home_error_loading_update) ?: ""
                                        else
                                            showError.value =
                                                act?.getString(R.string.home_error_loading_game) ?: ""
                                        gameModel.close()
                                    }
                                    showLoading.value = false
                                }
                            }
                        },
                        onLongClick = {
                            menuAnchor.value = coordinates?.takeIf { it.isAttached }?.toWindowIntRect()
                            viewModel.mainViewModel?.selected = gameModel
                            showAppActions.value = true
                            selectedModel.value = gameModel
                        }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(selectionColor)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!gameModel.titleId.isNullOrEmpty()
                        && (gameModel.titleId != "0000000000000000" || gameModel.type == FileType.Nro)
                    ) {
                        if (gameModel.icon?.isNotEmpty() == true) {
                            val size = ListImageSize / Resources.getSystem().displayMetrics.density
                            GameCoverImage(
                                iconBase64 = gameModel.icon,
                                contentDescription = stringResource(R.string.game_icon_desc, gameModel.titleName ?: ""),
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .width(size.roundToInt().dp)
                                    .height(size.roundToInt().dp)
                            )
                        } else if (gameModel.type == FileType.Nro) NROIcon()
                        else NotAvailableIcon()
                    } else NotAvailableIcon()
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = gameModel.titleName ?: "",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = gameModel.developer ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = gameModel.titleId ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(
                        modifier = Modifier.padding(start = 12.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = gameModel.version ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End
                        )
                        Text(
                            text = String.format(Locale.getDefault(), "%.2f GB", gameModel.fileSize),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End
                        )
                    }
                }
            }
        }

        @OptIn(ExperimentalFoundationApi::class)
        @Composable
        fun GridGameItem(
            gameModel: GameModel,
            viewModel: HomeViewModel,
            showAppActions: MutableState<Boolean>,
            showLoading: MutableState<Boolean>,
            selectedModel: MutableState<GameModel?>,
            showError: MutableState<String>,
            menuAnchor: MutableState<IntRect?>
        ) {
            remember { selectedModel }
            val selectionColor =
                if (selectedModel.value == gameModel) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent

            var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .glassPanel(shape = MaterialTheme.shapes.medium)
                    .onGloballyPositioned { coordinates = it }
                    .combinedClickable(
                        onClick = {
                            if (viewModel.mainViewModel?.selected != null) {
                                showAppActions.value = false
                                viewModel.mainViewModel.apply { selected = null }
                                selectedModel.value = null
                            } else if (gameModel.titleId.isNullOrEmpty()
                                || gameModel.titleId != "0000000000000000"
                                || gameModel.type == FileType.Nro
                            ) {
                                thread {
                                    showLoading.value = true

                                    // Push the cheats before starting
                                    val tId = gameModel.titleId ?: ""
                                    val act = viewModel.activity

                                    val success = viewModel.mainViewModel?.loadGame(gameModel) ?: false
                                    if (success == 1) {
                                        launchOnUiThread { viewModel.mainViewModel?.navigateToGame() }
                                    } else {
                                        if (success == -2)
                                            showError.value =
                                                act?.getString(R.string.home_error_loading_update) ?: ""
                                        else
                                            showError.value =
                                                act?.getString(R.string.home_error_loading_game) ?: ""
                                        gameModel.close()
                                    }
                                    showLoading.value = false
                                }
                            }
                        },
                        onLongClick = {
                            menuAnchor.value = coordinates?.takeIf { it.isAttached }?.toWindowIntRect()
                            viewModel.mainViewModel?.selected = gameModel
                            showAppActions.value = true
                            selectedModel.value = gameModel
                        }
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(selectionColor)
                        .padding(4.dp)
                ) {
                    if (!gameModel.titleId.isNullOrEmpty()
                        && (gameModel.titleId != "0000000000000000" || gameModel.type == FileType.Nro)
                    ) {
                        if (gameModel.icon?.isNotEmpty() == true) {
                            GameCoverImage(
                                iconBase64 = gameModel.icon,
                                contentDescription = stringResource(R.string.game_icon_desc, gameModel.titleName ?: ""),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .align(Alignment.CenterHorizontally)
                            )
                        } else if (gameModel.type == FileType.Nro) NROIcon()
                        else NotAvailableIcon()
                    } else NotAvailableIcon()
                    Text(
                        text = gameModel.titleName ?: stringResource(R.string.game_not_available),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .basicMarquee()
                    )
                }
            }
        }

        @Composable
        fun NotAvailableIcon() {
            val size = ListImageSize / Resources.getSystem().displayMetrics.density
            Icon(
                Icons.Filled.Add,
                contentDescription = stringResource(R.string.game_not_available),
                modifier = Modifier
                    .padding(end = 8.dp)
                    .width(size.roundToInt().dp)
                    .height(size.roundToInt().dp)
            )
        }

        @Composable
        fun NROIcon() {
            val size = ListImageSize / Resources.getSystem().displayMetrics.density
            Image(
                painter = painterResource(id = R.drawable.icon_nro),
                contentDescription = "NRO",
                modifier = Modifier
                    .padding(end = 8.dp)
                    .width(size.roundToInt().dp)
                    .height(size.roundToInt().dp)
            )
        }
    }

    @Preview
    @Composable
    fun HomePreview() {
        Home(isPreview = true)
    }
}

internal data class GameMenuAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val highlighted: Boolean = false,
    val destructive: Boolean = false
)

// Per-game controller layout editor, opened from the game menu.
// Wires the editor to the selected game's titleId and the current
// Melo settings, and persists the result for that game only.
@Composable
private fun MeloLayoutEditorDialog(
    titleId: String,
    gameTitle: String?,
    activity: Activity,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val initialLayout = remember { MeloLayoutStore.load(context, titleId) }
    val qs = remember { QuickSettings(activity) }
    var meloControllerScale by remember { mutableStateOf(qs.meloControllerScale) }
    var meloButtonSlide by remember { mutableStateOf(qs.meloButtonSlide) }
    var meloJoystickDpad by remember { mutableStateOf(qs.meloJoystickDpad) }
    var meloHaptics by remember { mutableStateOf(qs.meloHaptics) }

    fun persistMeloSettings() {
        val q = QuickSettings(activity)
        q.meloControllerScale = meloControllerScale
        q.meloButtonSlide = meloButtonSlide
        q.meloJoystickDpad = meloJoystickDpad
        q.meloHaptics = meloHaptics
        q.save()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        MeloLayoutEditor(
            initialLayout = initialLayout,
            gameId = titleId,
            gameName = gameTitle,
            globalScale = meloControllerScale,
            onGlobalScaleChange = { meloControllerScale = it; persistMeloSettings() },
            slideEnabled = meloButtonSlide,
            onSlideEnabledChange = { meloButtonSlide = it; persistMeloSettings() },
            dpadAsStick = meloJoystickDpad,
            onDpadAsStickChange = { meloJoystickDpad = it; persistMeloSettings() },
            hapticsEnabled = meloHaptics,
            onHapticsEnabledChange = { meloHaptics = it; persistMeloSettings() },
            onDone = { layout ->
                MeloLayoutStore.save(context, layout, titleId)
                persistMeloSettings()
            },
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun LibrarySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = modifier
            .height(48.dp)
            .glassPanel(shape = shape)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = stringResource(R.string.home_search_desc),
            modifier = Modifier.size(22.dp),
            tint = contentColor.copy(alpha = 0.6f)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            val searchState = rememberTextFieldState(initialText = query)
            LaunchedEffect(query) {
                if (searchState.text.toString() != query) {
                    searchState.edit { replace(0, length, query) }
                }
            }
            LaunchedEffect(searchState) {
                snapshotFlow { searchState.text.toString() }.collect { text ->
                    if (text != query) onQueryChange(text)
                }
            }
            if (searchState.text.isEmpty()) {
                Text(
                    text = stringResource(R.string.home_search_desc),
                    style = MaterialTheme.typography.bodyLarge,
                    color = contentColor.copy(alpha = 0.5f)
                )
            }
            BasicTextField(
                state = searchState,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = contentColor),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun PathBuilder.roundedSquare(x: Float, y: Float, size: Float, radius: Float) {
    moveTo(x + radius, y)
    horizontalLineTo(x + size - radius)
    quadTo(x + size, y, x + size, y + radius)
    verticalLineTo(y + size - radius)
    quadTo(x + size, y + size, x + size - radius, y + size)
    horizontalLineTo(x + radius)
    quadTo(x, y + size, x, y + size - radius)
    verticalLineTo(y + radius)
    quadTo(x, y, x + radius, y)
    close()
}

private fun materialVector(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = PathParser().parsePathString(pathData).toNodes(),
        fill = SolidColor(Color.Black)
    ).build()

private val SaveIcon: ImageVector by lazy {
    materialVector(
        "Save",
        "M17,3H5C3.89,3 3,3.9 3,5v14c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2V7l-4,-4zM12,19c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3 3,1.34 3,3 -1.34,3 -3,3zM15,9H5V5h10v4z"
    )
}

private val DlcIcon: ImageVector by lazy {
    materialVector(
        "Extension",
        "M20.5,11H19V7c0,-1.1 -0.9,-2 -2,-2h-4V3.5C13,2.12 11.88,1 10.5,1S8,2.12 8,3.5V5H4c-1.1,0 -1.99,0.9 -1.99,2v3.8H3.5c1.49,0 2.7,1.21 2.7,2.7s-1.21,2.7 -2.7,2.7H2V20c0,1.1 0.9,2 2,2h3.8v-1.5c0,-1.49 1.21,-2.7 2.7,-2.7 1.49,0 2.7,1.21 2.7,2.7V22H17c1.1,0 2,-0.9 2,-2v-4h1.5c1.38,0 2.5,-1.12 2.5,-2.5S21.88,11 20.5,11z"
    )
}

private val LibraryGridIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "LibraryGrid",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).path(fill = SolidColor(Color.Black)) {
        roundedSquare(3f, 3f, 8f, 2.5f)
        roundedSquare(13f, 3f, 8f, 2.5f)
        roundedSquare(3f, 13f, 8f, 2.5f)
        roundedSquare(13f, 13f, 8f, 2.5f)
    }.build()
}

@Composable
private fun elevatedSurfaceColor(): Color =
    lerp(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface, 0.08f)

private fun LayoutCoordinates.toWindowIntRect(): IntRect {
    val bounds = boundsInWindow()
    return IntRect(
        bounds.left.roundToInt(),
        bounds.top.roundToInt(),
        bounds.right.roundToInt(),
        bounds.bottom.roundToInt()
    )
}

private class GameMenuPositionProvider(
    private val anchor: IntRect,
    private val margin: Int
) : PopupPositionProvider {

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val width = popupContentSize.width
        val height = popupContentSize.height

        val x = (anchor.center.x - width / 2)
            .coerceIn(margin, (windowSize.width - width - margin).coerceAtLeast(margin))

        val below = anchor.bottom + margin
        val above = anchor.top - margin - height
        val fitsBelow = below + height + margin <= windowSize.height
        val fitsAbove = above >= margin
        val preferBelow = anchor.center.y < windowSize.height / 2

        val y = when {
            preferBelow && fitsBelow -> below
            !preferBelow && fitsAbove -> above
            fitsBelow -> below
            fitsAbove -> above
            else -> below.coerceIn(margin, (windowSize.height - height - margin).coerceAtLeast(margin))
        }
        return IntOffset(x, y)
    }
}
// Game cover loaded with Coil: the Base64 payload is decoded to bytes here,
// the bitmap itself is decoded off the main thread by Coil.
@Composable
private fun GameCoverImage(
    iconBase64: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val iconBytes = remember(iconBase64) {
        iconBase64?.let { runCatching { Base64.getDecoder().decode(it) }.getOrNull() }
    }
    if (iconBytes != null) {
        AsyncImage(
            model = iconBytes,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
        )
    }
}

// Empty library state: no games at all, or nothing matches the search.
@Composable
private fun LibraryEmptyState(
    isSearching: Boolean,
    onClearSearch: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = if (isSearching) Icons.Outlined.SearchOff else Icons.Outlined.VideogameAsset,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(if (isSearching) R.string.library_no_results_title else R.string.library_empty_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(if (isSearching) R.string.library_no_results_desc else R.string.library_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        if (isSearching) {
            TextButton(
                onClick = onClearSearch,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(text = stringResource(R.string.library_clear_search_desc))
            }
        } else {
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(text = stringResource(R.string.settings_title))
            }
        }
    }
}

// Skeleton placeholders shown while the library loads.
@Composable
private fun LibraryShimmer(isGrid: Boolean) {
    val transition = rememberInfiniteTransition(label = "library shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmer alpha",
    )
    val placeholder = Modifier
        .glassPanel(shape = RoundedCornerShape(16.dp))
        .alpha(alpha)
    if (isGrid) {
        val size = HomeViews.GridImageSize / Resources.getSystem().displayMetrics.density
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = (size + 4).dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            items(6) {
                Column(modifier = Modifier.padding(4.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .then(placeholder),
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(14.dp)
                            .then(placeholder),
                    )
                }
            }
        }
    } else {
        val size = HomeViews.ListImageSize / Resources.getSystem().displayMetrics.density
        LazyColumn(Modifier.fillMaxSize()) {
            items(5) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(size.roundToInt().dp).then(placeholder))
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.6f)
                                .height(16.dp)
                                .then(placeholder),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.4f)
                                .height(12.dp)
                                .then(placeholder),
                        )
                    }
                }
            }
        }
    }
}
