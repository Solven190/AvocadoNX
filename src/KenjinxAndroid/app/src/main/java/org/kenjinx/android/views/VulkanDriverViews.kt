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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.anggrayudi.storage.extension.launchOnUiThread
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.kenjinx.android.ui.theme.glassPanel
import org.kenjinx.android.viewmodels.DriverMetadata
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.viewmodels.VulkanDriverViewModel
import org.kenjinx.android.widgets.SimpleAlertDialog

class VulkanDriverViews {
    companion object {

        // GPU driver page
        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun Main(navController: NavHostController, mainViewModel: MainViewModel) {
            val activity = mainViewModel.activity
            val driverViewModel = remember { VulkanDriverViewModel(activity) }
            val isNavigating = remember { mutableStateOf(false) }
            val searchOpen = remember { mutableStateOf(false) }
            val query = remember { mutableStateOf("") }
            val drivers = remember { mutableStateOf<List<DriverMetadata>>(emptyList()) }
            val loading = remember { mutableStateOf(true) }
            val refreshTick = remember { mutableStateOf(0) }
            val selectedPath = remember { mutableStateOf("") }
            val addDone = remember { mutableStateOf(false) }
            val showDeleteDialog = remember { mutableStateOf(false) }
            val pendingDeleteDriver = remember { mutableStateOf<DriverMetadata?>(null) }

            LaunchedEffect(refreshTick.value) {
                loading.value = true
                val loaded = withContext(Dispatchers.IO) {
                    driverViewModel.getAvailableDrivers()
                }
                drivers.value = loaded
                selectedPath.value = driverViewModel.selected
                loading.value = false
            }

            LaunchedEffect(addDone.value) {
                if (addDone.value) {
                    addDone.value = false
                    refreshTick.value++
                }
            }

            val filtered = if (query.value.isBlank()) {
                drivers.value
            } else {
                drivers.value.filter { driver ->
                    driver.libraryName.contains(query.value, ignoreCase = true) ||
                        driver.driverVersion.contains(query.value, ignoreCase = true) ||
                        driver.description.contains(query.value, ignoreCase = true)
                }
            }

            // Select now (saves immediately); revert on failure.
            fun selectDriver(path: String) {
                if (path == selectedPath.value) return
                val previous = selectedPath.value
                selectedPath.value = path
                driverViewModel.selected = path
                val ok = runCatching { driverViewModel.saveSelected() }.isSuccess
                if (!ok) {
                    selectedPath.value = previous
                    driverViewModel.selected = previous
                }
            }

            // Delete confirmation
            SimpleAlertDialog.Confirmation(
                showDialog = showDeleteDialog,
                title = stringResource(R.string.common_delete),
                message = stringResource(
                    R.string.mods_delete_message,
                    pendingDeleteDriver.value?.libraryName ?: ""
                ),
                confirmText = stringResource(R.string.common_delete),
                dismissText = stringResource(R.string.common_cancel),
                onConfirm = {
                    val driver = pendingDeleteDriver.value
                    if (driver != null) {
                        thread {
                            runCatching { driverViewModel.remove(driver) }
                            launchOnUiThread { refreshTick.value++ }
                        }
                    }
                }
            )

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = stringResource(R.string.driver_list_title),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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
                        onClick = { driverViewModel.add(addDone) }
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

                    // Default card (always present)
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPanel(RoundedCornerShape(20.dp))
                                .clickable { selectDriver("") }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selectedPath.value.isEmpty(),
                                    onClick = { selectDriver("") }
                                )
                                Text(
                                    text = stringResource(R.string.controller_layout_default),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp)
                                )
                            }
                        }
                    }

                    if (loading.value) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            SavesViews.ManageEmptyStateCard(
                                title = stringResource(R.string.driver_empty),
                                body = stringResource(R.string.driver_empty_hint),
                                actionLabel = stringResource(R.string.action_add),
                                onAction = { driverViewModel.add(addDone) }
                            )
                        }
                    } else {
                        itemsIndexed(filtered, key = { _, driver -> driver.driverPath }) { _, driver ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassPanel(RoundedCornerShape(20.dp))
                                    .clickable { selectDriver(driver.driverPath) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = (selectedPath.value == driver.driverPath),
                                        onClick = { selectDriver(driver.driverPath) }
                                    )
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(start = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = driver.libraryName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (driver.driverVersion.isNotEmpty()) {
                                            Text(
                                                text = driver.driverVersion,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (driver.description.isNotEmpty()) {
                                            Text(
                                                text = driver.description,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            pendingDeleteDriver.value = driver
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
