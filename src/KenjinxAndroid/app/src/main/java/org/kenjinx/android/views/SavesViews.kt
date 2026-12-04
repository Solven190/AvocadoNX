package org.kenjinx.android.views

import org.kenjinx.android.R

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.documentfile.provider.DocumentFile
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
import org.kenjinx.android.saves.SaveFolderMeta
import org.kenjinx.android.saves.deleteSaveFolder
import org.kenjinx.android.saves.ExportProgress
import org.kenjinx.android.saves.exportSaveFolderToZip
import org.kenjinx.android.saves.exportSaveToZip
import org.kenjinx.android.saves.importSaveFromZip
import org.kenjinx.android.saves.listSaveFoldersForTitle
import org.kenjinx.android.saves.suggestedCreateDocNameForExport
import org.kenjinx.android.ui.theme.glassPanel
import org.kenjinx.android.viewmodels.GameModel
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.widgets.SimpleAlertDialog

// Save entry with size and date
private data class SaveEntryUi(
    val meta: SaveFolderMeta,
    val sizeBytes: Long,
    val lastModified: Long
)

class SavesViews {
    companion object {

        // Folder size
        fun folderSize(dir: File): Long =
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }

        // Newest file time
        fun folderLastModified(dir: File): Long {
            var newest = dir.lastModified()
            dir.walkTopDown().forEach { f ->
                if (f.isFile && f.lastModified() > newest) newest = f.lastModified()
            }
            return newest
        }

        // Size text
        fun formatBytes(bytes: Long): String {
            val kb = 1024.0
            return when {
                bytes < 1024 -> "$bytes B"
                bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / kb)
                bytes < 1024 * 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / (kb * kb))
                else -> String.format(Locale.US, "%.1f GB", bytes / (kb * kb * kb))
            }
        }

        // Date text
        private var dateLocale = Locale.getDefault()
        private var dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", dateLocale)

        fun formatDate(millis: Long): String {
            val locale = Locale.getDefault()
            if (locale != dateLocale) {
                dateLocale = locale
                dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", locale)
            }
            return dateFormat.format(Date(millis))
        }

        @Composable
        fun rememberBackGuard(): BackGuard {
            return remember { BackGuard() }
        }

        fun gameNameFor(games: List<GameModel>, selected: GameModel?, titleId: String): String {
            return if (titleId.isEmpty()) {
                ""
            } else {
                games.firstOrNull { it.titleId == titleId }?.titleName
                    ?: if (selected?.titleId == titleId) selected.titleName ?: "" else ""
            }
        }

        @Composable
        fun rememberSyncedTextFieldState(
            text: String,
            onTextChange: (String) -> Unit
        ): TextFieldState {
            val state = rememberTextFieldState(initialText = text)
            LaunchedEffect(text) {
                if (state.text.toString() != text) {
                    state.edit { replace(0, length, text) }
                }
            }
            LaunchedEffect(state) {
                snapshotFlow { state.text.toString() }.collect { newText ->
                    if (newText != text) onTextChange(newText)
                }
            }
            return state
        }

        // Search field
        @Composable
        fun ManageSearchField(
            query: String,
            onQueryChange: (String) -> Unit,
            hint: String
        ) {
            val searchState = rememberSyncedTextFieldState(query, onQueryChange)
            OutlinedTextField(
                state = searchState,
                lineLimits = TextFieldLineLimits.SingleLine,
                placeholder = { Text(text = hint) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null
                    )
                },
                trailingIcon = {
                    if (searchState.text.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = stringResource(R.string.library_clear_search_desc)
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Game picker
        @Composable
        fun GamePickerDropdown(
            games: List<GameModel>,
            selectedTitleId: String?,
            onSelect: (GameModel?) -> Unit
        ) {
            val open = remember { mutableStateOf(false) }
            val selectedName = games.firstOrNull { it.titleId == selectedTitleId }?.titleName
                ?: stringResource(R.string.manage_all_games)
            OutlinedButton(
                onClick = { open.value = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = selectedName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (open.value) {
                Dialog(onDismissRequest = { open.value = false }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .glassPanel(RoundedCornerShape(22.dp), isPopup = true)
                    ) {
                        LazyColumn(modifier = Modifier.padding(8.dp)) {
                            item {
                                Text(
                                    text = stringResource(R.string.manage_all_games),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelect(null)
                                            open.value = false
                                        }
                                        .padding(12.dp)
                                )
                            }
                            items(games) { game ->
                                Text(
                                    text = game.titleName ?: "",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onSelect(game)
                                            open.value = false
                                        }
                                        .padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Empty state card
        @Composable
        fun ManageEmptyStateCard(
            title: String,
            body: String,
            actionLabel: String? = null,
            onAction: (() -> Unit)? = null
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanel(RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (actionLabel != null) {
                        Button(onClick = { onAction?.invoke() }) {
                            Text(text = actionLabel)
                        }
                    }
                }
            }
        }

        // Saves page
        @OptIn(ExperimentalMaterial3Api::class)
        @Composable
        fun Main(navController: NavHostController, mainViewModel: MainViewModel) {
            val activity = mainViewModel.activity
            val selected = mainViewModel.selected
            val titleId = selected?.titleId ?: ""
            val gameName = selected?.titleName ?: ""
            val backGuard = SavesViews.rememberBackGuard()
            val searchOpen = remember { mutableStateOf(false) }
            val query = remember { mutableStateOf("") }
            val entries = remember { mutableStateOf<List<SaveEntryUi>>(emptyList()) }
            val loading = remember { mutableStateOf(true) }
            val refreshTick = remember { mutableStateOf(0) }
            val busy = remember { mutableStateOf(false) }
            val statusText = remember { mutableStateOf<String?>(null) }
            val showDeleteDialog = remember { mutableStateOf(false) }
            val pendingDeleteEntry = remember { mutableStateOf<SaveEntryUi?>(null) }
            val pendingExportEntry = remember { mutableStateOf<SaveEntryUi?>(null) }

            LaunchedEffect(titleId, refreshTick.value) {
                if (titleId.isEmpty()) {
                    entries.value = emptyList()
                    loading.value = false
                    return@LaunchedEffect
                }
                loading.value = true
                val loaded = withContext(Dispatchers.IO) {
                    listSaveFoldersForTitle(activity, titleId).map { meta ->
                        SaveEntryUi(meta, folderSize(meta.dir), folderLastModified(meta.dir))
                    }
                }
                entries.value = loaded
                loading.value = false
            }

            val filtered = if (query.value.isBlank()) {
                entries.value
            } else {
                entries.value.filter { entry ->
                    (entry.meta.titleName ?: "").contains(query.value, ignoreCase = true) ||
                        entry.meta.indexHex.contains(query.value, ignoreCase = true)
                }
            }

            // Import ZIP launcher
            val importZipLauncher = rememberLauncherForActivityResult(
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
                    busy.value = true
                    statusText.value = activity.getString(R.string.common_starting)
                    thread {
                        val result = importSaveFromZip(activity, uri) { prog ->
                            statusText.value = if (prog.currentEntry.isNotEmpty()) {
                                activity.getString(R.string.importing_entry, prog.currentEntry)
                            } else {
                                activity.getString(R.string.common_starting)
                            }
                        }
                        busy.value = false
                        statusText.value = null
                        refreshTick.value++
                        launchOnUiThread {
                            if (result.ok) {
                                val name = DocumentFile.fromSingleUri(activity, uri)?.name ?: ""
                                Toast.makeText(
                                    activity,
                                    activity.getString(R.string.imported_name, name),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    activity,
                                    activity.getString(
                                        R.string.import_failed_with_error,
                                        result.message
                                    ),
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }
            }

            // Export ZIP launcher
            val exportZipLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/zip")
            ) { uri: Uri? ->
                val folderEntry = pendingExportEntry.value
                pendingExportEntry.value = null
                if (uri != null && titleId.isNotEmpty()) {
                    busy.value = true
                    statusText.value = activity.getString(R.string.common_starting)
                    thread {
                        val onProgress: (ExportProgress) -> Unit = { prog ->
                            statusText.value = if (prog.currentPath.isNotEmpty()) {
                                activity.getString(R.string.exporting_path, prog.currentPath)
                            } else {
                                activity.getString(R.string.common_starting)
                            }
                        }
                        val result = if (folderEntry != null) {
                            exportSaveFolderToZip(activity, titleId, folderEntry.meta.dir, uri, onProgress)
                        } else {
                            exportSaveToZip(activity, titleId, uri, onProgress)
                        }
                        busy.value = false
                        statusText.value = null
                        launchOnUiThread {
                            Toast.makeText(
                                activity,
                                activity.getString(
                                    if (result.ok) R.string.save_export_success
                                    else R.string.save_export_failed
                                ),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }

            // Delete confirmation
            SimpleAlertDialog.Confirmation(
                showDialog = showDeleteDialog,
                title = stringResource(R.string.saves_delete_title),
                message = stringResource(
                    R.string.saves_delete_message,
                    gameName.ifEmpty { titleId }
                ),
                confirmText = stringResource(R.string.common_delete),
                dismissText = stringResource(R.string.common_cancel),
                onConfirm = {
                    if (titleId.isEmpty()) return@Confirmation
                    val dir = pendingDeleteEntry.value?.meta?.dir ?: return@Confirmation
                    pendingDeleteEntry.value = null
                    thread {
                        val result = deleteSaveFolder(activity, dir)
                        refreshTick.value++
                        launchOnUiThread {
                            Toast.makeText(
                                activity,
                                activity.getString(
                                    if (result.ok) R.string.saves_deleted
                                    else R.string.saves_delete_failed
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
                                Text(text = stringResource(R.string.saves_title))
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
                            ManageSearchField(
                                query = query.value,
                                onQueryChange = { query.value = it },
                                hint = stringResource(R.string.manage_search_hint)
                            )
                        }
                    }

                    // Backup card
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
                                    text = stringResource(R.string.saves_backup_game_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = stringResource(R.string.saves_backup_game_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            pendingExportEntry.value = null
                                            exportZipLauncher.launch(
                                                suggestedCreateDocNameForExport(activity, titleId)
                                            )
                                        },
                                        enabled = !busy.value && titleId.isNotEmpty(),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(text = stringResource(R.string.saves_backup_all_action))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            importZipLauncher.launch(
                                                arrayOf(
                                                    "application/zip",
                                                    "application/octet-stream",
                                                    "*/*"
                                                )
                                            )
                                        },
                                        enabled = !busy.value && titleId.isNotEmpty(),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(text = stringResource(R.string.saves_import_zip))
                                    }
                                }
                                if (busy.value) {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (statusText.value != null) {
                                        Text(
                                            text = statusText.value ?: "",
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
                            ManageEmptyStateCard(
                                title = stringResource(R.string.saves_empty_title),
                                body = stringResource(R.string.saves_empty_body)
                            )
                        }
                    } else if (filtered.isEmpty()) {
                        item {
                            ManageEmptyStateCard(
                                title = stringResource(R.string.saves_empty_title),
                                body = stringResource(R.string.saves_empty_body_game)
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
                                        text = entry.meta.titleName
                                            ?: entry.meta.titleId
                                            ?: entry.meta.indexHex,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.saves_entry_folder,
                                            entry.meta.indexHex
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                pendingExportEntry.value = entry
                                                exportZipLauncher.launch(
                                                    suggestedCreateDocNameForExport(
                                                        activity,
                                                        titleId
                                                    )
                                                )
                                            },
                                            enabled = !busy.value,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(text = stringResource(R.string.saves_export_zip))
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                pendingDeleteEntry.value = entry
                                                showDeleteDialog.value = true
                                            },
                                            enabled = !busy.value,
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(text = stringResource(R.string.saves_delete))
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

class BackGuard {
    private val isNavigating = mutableStateOf(false)

    fun navigate(onBack: () -> Unit) {
        if (!isNavigating.value) {
            isNavigating.value = true
            onBack()
            CoroutineScope(Dispatchers.Main).launch {
                delay(500)
                isNavigating.value = false
            }
        }
    }
}
