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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.kenjinx.android.ui.theme.glassPanel
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.viewmodels.TitleUpdateViewModel
import org.kenjinx.android.widgets.SimpleAlertDialog

// File size text
private fun formatBytes(bytes: Long): String {
    val kb = 1024.0
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / kb)
        bytes < 1024 * 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (kb * kb))
        else -> String.format(Locale.US, "%.1f GB", bytes / (kb * kb * kb))
    }
}

// Date text
private fun formatDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(millis))

class TitleUpdateViews {
    companion object {

        // Updates page
        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun Main(navController: NavHostController, mainViewModel: MainViewModel) {
            val selected = mainViewModel.selected
            val titleId = selected?.titleId ?: ""
            val gameName = selected?.titleName ?: ""
            val viewModel = remember(titleId) { TitleUpdateViewModel(titleId) }
            val isNavigating = remember { mutableStateOf(false) }
            val searchOpen = remember { mutableStateOf(false) }
            val query = remember { mutableStateOf("") }
            val showDeleteDialog = remember { mutableStateOf(false) }
            val pendingDeleteIndex = remember { mutableIntStateOf(0) }
            val pendingDeleteName = remember { mutableStateOf("") }

            val paths = remember { mutableStateListOf<String>() }
            viewModel.setPaths(paths)
            // Saved selection, applied once.
            var selectedIndex by remember {
                mutableIntStateOf(viewModel.data?.let { it.paths.indexOf(it.selected) + 1 } ?: 0)
            }

            // Existing files only; the index each row reports is its index
            // in the full list, so the saved selection still lines up.
            val visiblePaths = paths.mapIndexed { index, path -> (index + 1) to path }
                .filter { File(it.second).exists() }
            val filtered = if (query.value.isBlank()) {
                visiblePaths
            } else {
                visiblePaths.filter { (_, path) ->
                    File(path).name.contains(query.value, ignoreCase = true)
                }
            }

            // Select now (saves immediately); revert on failure.
            fun selectNow(index: Int) {
                if (index == selectedIndex) return
                val previous = selectedIndex
                selectedIndex = index
                val ok = runCatching { viewModel.select(index) }.isSuccess
                if (!ok) {
                    selectedIndex = previous
                }
            }

            // Delete confirmation
            SimpleAlertDialog.Confirmation(
                showDialog = showDeleteDialog,
                title = stringResource(R.string.common_delete),
                message = stringResource(R.string.mods_delete_message, pendingDeleteName.value),
                confirmText = stringResource(R.string.common_delete),
                dismissText = stringResource(R.string.common_cancel),
                onConfirm = {
                    val index = pendingDeleteIndex.value
                    if (index > 0) {
                        runCatching { viewModel.remove(index) }
                        // Re-read the selection (cleared if the removed update was selected).
                        selectedIndex = viewModel.data?.let { it.paths.indexOf(it.selected) + 1 } ?: 0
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
                                    text = stringResource(R.string.menu_manage_updates),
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
                            IconButton(onClick = {
                                if (!isNavigating.value) {
                                    isNavigating.value = true
                                    navController.popBackStack()
                                    CoroutineScope(Dispatchers.Main).launch {
                                        delay(500)
                                        isNavigating.value = false
                                    }
                                }
                            }) {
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

                    // None card (always present)
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPanel(RoundedCornerShape(20.dp))
                                .clickable { selectNow(0) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (selectedIndex == 0),
                                    onClick = { selectNow(0) }
                                )
                                Text(
                                    text = stringResource(R.string.update_none),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp)
                                )
                            }
                        }
                    }

                    items(filtered, key = { it.first }) { (itemIndex, path) ->
                        val file = File(path)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPanel(RoundedCornerShape(20.dp))
                                .clickable { selectNow(itemIndex) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = (selectedIndex == itemIndex),
                                    onClick = { selectNow(itemIndex) }
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.saves_entry_size_date,
                                            formatBytes(file.length()),
                                            formatDate(file.lastModified())
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        pendingDeleteIndex.intValue = itemIndex
                                        pendingDeleteName.value = file.name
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
