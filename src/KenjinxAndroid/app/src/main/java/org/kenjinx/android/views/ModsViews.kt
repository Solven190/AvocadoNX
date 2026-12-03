package org.kenjinx.android.views

import org.kenjinx.android.R

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.kenjinx.android.cheats.deleteMod
import org.kenjinx.android.cheats.importModsZip
import org.kenjinx.android.cheats.listMods
import org.kenjinx.android.ui.theme.glassPanel
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.widgets.SimpleAlertDialog

// Mod entry with size and date
private data class ModEntryUi(
    val name: String,
    val sizeBytes: Long,
    val lastModified: Long
)

// Mod folder
private fun modDir(activity: Activity, titleId: String, modName: String): File =
    File(
        File(activity.getExternalFilesDir(null), "sdcard/atmosphere/contents/${titleId.trim().uppercase()}"),
        modName
    )

// Folder size
private fun folderSize(dir: File): Long =
    dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

// Newest file time
private fun folderLastModified(dir: File): Long {
    var newest = dir.lastModified()
    dir.walkTopDown().forEach { f ->
        if (f.isFile && f.lastModified() > newest) newest = f.lastModified()
    }
    return newest
}

// Size text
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

class ModsViews {
    companion object {

        // Mods page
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
            val entries = remember { mutableStateOf<List<ModEntryUi>>(emptyList()) }
            val loading = remember { mutableStateOf(true) }
            val refreshTick = remember { mutableStateOf(0) }
            val importBusy = remember { mutableStateOf(false) }
            val importProgress = remember { mutableFloatStateOf(0f) }
            val importStatusText = remember { mutableStateOf("") }
            val showDeleteDialog = remember { mutableStateOf(false) }
            val pendingDelete = remember { mutableStateOf("") }

            LaunchedEffect(titleId, refreshTick.value) {
                if (titleId.isEmpty()) {
                    entries.value = emptyList()
                    loading.value = false
                    return@LaunchedEffect
                }
                loading.value = true
                val loaded = withContext(Dispatchers.IO) {
                    listMods(activity, titleId).map { name ->
                        val dir = modDir(activity, titleId, name)
                        ModEntryUi(name, folderSize(dir), folderLastModified(dir))
                    }
                }
                entries.value = loaded
                loading.value = false
            }

            val filtered = if (query.value.isBlank()) {
                entries.value
            } else {
                entries.value.filter { entry ->
                    entry.name.contains(query.value, ignoreCase = true)
                }
            }

            // Import ZIP launcher
            val pickModZipLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null && titleId.isNotEmpty()) {
                    try {
                        activity.contentResolver.takePersistableUriPermission(
                            uri,
                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (_: Exception) {
                    }
                    importBusy.value = true
                    importProgress.floatValue = 0f
                    importStatusText.value = activity.getString(R.string.common_starting)
                    thread {
                        val res = importModsZip(activity, titleId, uri) { prog ->
                            importProgress.floatValue = prog.fraction
                            importStatusText.value = if (prog.currentEntry.isNotEmpty()) {
                                activity.getString(R.string.copying_entry, prog.currentEntry)
                            } else {
                                activity.getString(R.string.copying_progress, (prog.fraction * 100).toInt())
                            }
                        }
                        refreshTick.value++
                        importBusy.value = false
                        launchOnUiThread {
                            val msg = if (res.ok) {
                                activity.getString(R.string.imported_list, res.imported.joinToString(", "))
                            } else {
                                activity.getString(R.string.import_failed)
                            }
                            Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            // Delete confirmation
            SimpleAlertDialog.Confirmation(
                showDialog = showDeleteDialog,
                title = stringResource(R.string.mods_delete_title),
                message = stringResource(R.string.mods_delete_message, pendingDelete.value),
                confirmText = stringResource(R.string.common_delete),
                dismissText = stringResource(R.string.common_cancel),
                onConfirm = {
                    val name = pendingDelete.value
                    if (titleId.isEmpty() || name.isEmpty()) return@Confirmation
                    thread {
                        val ok = deleteMod(activity, titleId, name)
                        refreshTick.value++
                        launchOnUiThread {
                            Toast.makeText(
                                activity,
                                activity.getString(
                                    if (ok) R.string.mods_deleted
                                    else R.string.mods_delete_failed
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            )

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(text = stringResource(R.string.menu_manage_mods))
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
                                    text = stringResource(R.string.mods_import_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.mods_import_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        pickModZipLauncher.launch(
                                            arrayOf(
                                                "application/zip",
                                                "application/octet-stream",
                                                "*/*"
                                            )
                                        )
                                    },
                                    enabled = !importBusy.value && titleId.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(text = stringResource(R.string.mods_import_zip))
                                }
                                if (importBusy.value) {
                                    LinearProgressIndicator(
                                        progress = { importProgress.floatValue },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (importStatusText.value.isNotEmpty()) {
                                        Text(
                                            text = importStatusText.value,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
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
                                title = stringResource(R.string.mods_empty_title),
                                body = stringResource(R.string.mods_empty_body)
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            SavesViews.ManageEmptyStateCard(
                                title = stringResource(R.string.mods_empty_title),
                                body = stringResource(R.string.mods_empty_body),
                                actionLabel = stringResource(R.string.mods_import_zip),
                                onAction = {
                                    pickModZipLauncher.launch(
                                        arrayOf(
                                            "application/zip",
                                            "application/octet-stream",
                                            "*/*"
                                        )
                                    )
                                }
                            )
                        }
                    } else {
                        items(filtered) { entry ->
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
                                        text = entry.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.saves_entry_size_date,
                                            formatBytes(entry.sizeBytes),
                                            formatDate(entry.lastModified)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            pendingDelete.value = entry.name
                                            showDeleteDialog.value = true
                                        },
                                        enabled = !importBusy.value,
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.error
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(text = stringResource(R.string.common_delete))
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
