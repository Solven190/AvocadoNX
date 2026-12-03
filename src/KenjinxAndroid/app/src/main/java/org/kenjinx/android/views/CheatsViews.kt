package org.kenjinx.android.views

import org.kenjinx.android.R

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.navigation.NavHostController
import com.anggrayudi.storage.extension.launchOnUiThread
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.kenjinx.android.cheats.CheatItem
import org.kenjinx.android.cheats.CheatPrefs
import org.kenjinx.android.cheats.applyCheatSelectionOnDisk
import org.kenjinx.android.cheats.importCheatTxt
import org.kenjinx.android.cheats.loadCheatsFromDisk
import org.kenjinx.android.ui.theme.glassPanel
import org.kenjinx.android.viewmodels.MainViewModel

class CheatsViews {
    companion object {

        // Cheats page
        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun Main(navController: NavHostController, mainViewModel: MainViewModel) {
            val activity = mainViewModel.activity
            val games = mainViewModel.homeViewModel.gameList
            val selected = mainViewModel.selected
            val pickedTitleId = remember { mutableStateOf(selected?.titleId ?: "") }
            val titleId = pickedTitleId.value
            val gameName = if (titleId.isEmpty()) {
                ""
            } else {
                games.firstOrNull { it.titleId == titleId }?.titleName
                    ?: if (selected?.titleId == titleId) selected.titleName ?: "" else ""
            }
            val isNavigating = remember { mutableStateOf(false) }
            val searchOpen = remember { mutableStateOf(false) }
            val query = remember { mutableStateOf("") }
            val cheats = remember { mutableStateOf<List<CheatItem>>(emptyList()) }
            val enabledCheatKeys = remember { mutableStateOf(mutableSetOf<String>()) }
            val savedKeys = remember { mutableStateOf(setOf<String>()) }
            val loading = remember { mutableStateOf(true) }
            val refreshTick = remember { mutableStateOf(0) }
            val saving = remember { mutableStateOf(false) }

            val dirty = enabledCheatKeys.value != savedKeys.value

            LaunchedEffect(titleId, refreshTick.value) {
                if (titleId.isEmpty()) {
                    cheats.value = emptyList()
                    enabledCheatKeys.value = mutableSetOf()
                    savedKeys.value = emptySet()
                    loading.value = false
                    return@LaunchedEffect
                }
                loading.value = true
                val loaded = withContext(Dispatchers.IO) {
                    loadCheatsFromDisk(activity, titleId)
                }
                val enabled = CheatPrefs(activity).getEnabled(titleId)
                cheats.value = loaded
                enabledCheatKeys.value = enabled
                savedKeys.value = enabled.toSet()
                loading.value = false
            }

            val filtered = if (query.value.isBlank()) {
                cheats.value
            } else {
                cheats.value.filter { cheat ->
                    cheat.name.contains(query.value, ignoreCase = true)
                }
            }

            val grouped = filtered.groupBy { it.buildId }.toSortedMap()

            // Save selection
            val saveCheats = {
                if (titleId.isNotEmpty() && !saving.value) {
                    saving.value = true
                    val keys = enabledCheatKeys.value.toSet()
                    thread {
                        val ok = applyCheatSelectionOnDisk(activity, titleId, keys)
                        if (ok) {
                            CheatPrefs(activity).setEnabled(titleId, keys)
                        }
                        launchOnUiThread {
                            saving.value = false
                            if (ok) {
                                refreshTick.value++
                                Toast.makeText(
                                    activity,
                                    activity.getString(R.string.cheats_save_success),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    activity,
                                    activity.getString(R.string.cheats_save_failed),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }
            }

            // Import .txt launcher
            val importCheatLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null && titleId.isNotEmpty()) {
                    // Only accept .txt files
                    val okExt = runCatching {
                        DocumentFile.fromSingleUri(activity, uri)?.name?.lowercase()?.endsWith(".txt") == true
                    }.getOrElse { false }
                    if (!okExt) {
                        Toast.makeText(activity, activity.getString(R.string.cheat_import_select_txt), Toast.LENGTH_SHORT).show()
                        return@rememberLauncherForActivityResult
                    }

                    val res = importCheatTxt(activity, titleId, uri)
                    if (res.isSuccess) {
                        Toast.makeText(activity, activity.getString(R.string.imported_name, res.getOrNull()?.name), Toast.LENGTH_SHORT).show()
                        refreshTick.value++
                    } else {
                        Toast.makeText(activity, activity.getString(R.string.import_failed_with_error, res.exceptionOrNull()?.message), Toast.LENGTH_LONG).show()
                    }
                }
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = stringResource(R.string.menu_manage_cheats),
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
                            if (dirty) {
                                TextButton(
                                    onClick = { enabledCheatKeys.value = savedKeys.value.toMutableSet() },
                                    enabled = !saving.value
                                ) {
                                    Text(text = stringResource(R.string.common_cancel))
                                }
                                TextButton(
                                    onClick = { saveCheats() },
                                    enabled = !saving.value
                                ) {
                                    Text(text = stringResource(R.string.common_save))
                                }
                            }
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
                }
            ) { contentPadding ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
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

                    if (dirty) {
                        item {
                            Text(
                                text = stringResource(R.string.cheats_unsaved_changes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        SavesViews.GamePickerDropdown(
                            games = games,
                            selectedTitleId = titleId.ifEmpty { null },
                            onSelect = { pickedTitleId.value = it?.titleId ?: "" }
                        )
                    }

                    // Import card
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPanel(RoundedCornerShape(22.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.cheats_import_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.cheats_import_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        importCheatLauncher.launch(arrayOf("text/plain", "text/*", "*/*"))
                                    },
                                    enabled = titleId.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(text = stringResource(R.string.cheats_import_txt))
                                }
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
                    } else if (titleId.isEmpty()) {
                        item {
                            SavesViews.ManageEmptyStateCard(
                                title = stringResource(R.string.cheats_empty_title),
                                body = stringResource(R.string.cheats_empty_body)
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            SavesViews.ManageEmptyStateCard(
                                title = stringResource(R.string.cheats_empty_title),
                                body = stringResource(R.string.cheats_empty_body),
                                actionLabel = stringResource(R.string.cheats_import_txt),
                                onAction = {
                                    importCheatLauncher.launch(arrayOf("text/plain", "text/*", "*/*"))
                                }
                            )
                        }
                    } else {
                        for ((buildId, groupCheats) in grouped) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .glassPanel(RoundedCornerShape(20.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                R.string.cheats_group_buildid,
                                                buildId
                                            ),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$buildId.txt",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        for (cheat in groupCheats) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = cheat.name,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .padding(end = 12.dp)
                                                )
                                                val checked = enabledCheatKeys.value.contains(cheat.key)
                                                Switch(
                                                    checked = checked,
                                                    onCheckedChange = { isOn ->
                                                        enabledCheatKeys.value =
                                                            enabledCheatKeys.value.toMutableSet().apply {
                                                                if (isOn) add(cheat.key) else remove(cheat.key)
                                                            }
                                                    }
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
    }
}
