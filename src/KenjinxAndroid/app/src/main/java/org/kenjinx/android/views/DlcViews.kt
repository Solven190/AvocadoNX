package org.kenjinx.android.views

import org.kenjinx.android.R

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import org.kenjinx.android.ui.theme.glassPanel
import org.kenjinx.android.viewmodels.DlcItem
import org.kenjinx.android.viewmodels.DlcViewModel
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.widgets.SimpleAlertDialog

class DlcViews {
    companion object {

        // DLC page
        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun Main(navController: NavHostController, mainViewModel: MainViewModel) {
            val selected = mainViewModel.selected
            val titleId = selected?.titleId ?: ""
            val gameName = selected?.titleName ?: ""
            val viewModel = remember(titleId) { DlcViewModel(titleId) }
            val backGuard = SavesViews.rememberBackGuard()
            val searchOpen = remember { mutableStateOf(false) }
            val query = remember { mutableStateOf("") }
            val showDeleteDialog = remember { mutableStateOf(false) }
            val pendingDeleteItem = remember { mutableStateOf<DlcItem?>(null) }

            val dlcItems = remember { SnapshotStateList<DlcItem>() }
            viewModel.setDlcItems(dlcItems)
            val refreshTick = remember { mutableStateOf(0) }
            LaunchedEffect(titleId, refreshTick.value) {
                viewModel.refresh()
            }
            val filtered = if (query.value.isBlank()) {
                dlcItems
            } else {
                dlcItems.filter { item ->
                    item.name.contains(query.value, ignoreCase = true)
                }
            }

            // Toggle now (saves immediately); revert on failure.
            fun toggleNow(item: DlcItem) {
                item.isEnabled.value = !item.isEnabled.value
                val ok = runCatching { viewModel.saveChanges() }.getOrDefault(false)
                if (!ok) {
                    item.isEnabled.value = !item.isEnabled.value
                }
            }

            // Delete confirmation
            SimpleAlertDialog.Confirmation(
                showDialog = showDeleteDialog,
                title = stringResource(R.string.common_delete),
                message = stringResource(
                    R.string.mods_delete_message,
                    pendingDeleteItem.value?.name ?: ""
                ),
                confirmText = stringResource(R.string.common_delete),
                dismissText = stringResource(R.string.common_cancel),
                onConfirm = {
                    val item = pendingDeleteItem.value
                    if (item != null) {
                        runCatching { viewModel.remove(item) }
                    }
                }
            )

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = stringResource(R.string.menu_manage_dlc),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (gameName.isNotEmpty()) {
                                    Text(
                                        text = gameName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { backGuard.navigate { navController.popBackStack() } }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back)
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { searchOpen.value = !searchOpen.value }) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = stringResource(R.string.manage_search_hint)
                                )
                            }
                            IconButton(onClick = { refreshTick.value++ }) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.manage_refresh)
                                )
                            }
                        }
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { if (titleId.isNotEmpty()) viewModel.add() }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.action_add)
                        )
                    }
                }
            ) { contentPadding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp)
                ) {
                    if (searchOpen.value) {
                        item {
                            SavesViews.ManageSearchField(
                                query = query.value,
                                onQueryChange = { query.value = it },
                                hint = stringResource(R.string.manage_search_hint)
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            SavesViews.ManageEmptyStateCard(
                                title = stringResource(R.string.dlc_empty),
                                body = stringResource(R.string.dlc_empty_hint),
                                actionLabel = stringResource(R.string.action_add),
                                onAction = { if (titleId.isNotEmpty()) viewModel.add() }
                            )
                        }
                    } else {
                        items(filtered, key = { it.fullPath }) { dlcItem ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassPanel(RoundedCornerShape(20.dp))
                                    .clickable { toggleNow(dlcItem) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = dlcItem.isEnabled.value,
                                        onCheckedChange = { toggleNow(dlcItem) }
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = dlcItem.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (dlcItem.titleId.isNotEmpty()) {
                                            Text(
                                                text = dlcItem.titleId,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            pendingDeleteItem.value = dlcItem
                                            showDeleteDialog.value = true
                                        }
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = stringResource(R.string.action_remove),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
